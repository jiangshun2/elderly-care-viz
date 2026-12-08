package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.dto.ServiceOrderActionRequest;
import com.eldercare.dto.ServiceOrderCreateRequest;
import com.eldercare.mapper.ServiceOrderWorkflowMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServiceOrderWorkflowService {
    /** 可派单、改派的岗位。老人和子女只能登记与确认，不能审核自己的需求。 */
    private static final Set<String> MANAGERS = Set.of("community_admin", "personal");
    /** 老人、子女也要能提交服务需求，否则闭环只存在于浏览器。 */
    private static final Set<String> REQUESTERS = Set.of("community_admin", "personal", "elder", "family");
    /** 需求审核仍集中在社区管理员，避免自建自审 */
    private static final Set<String> APPROVERS = Set.of("community_admin");
    private final ServiceOrderWorkflowMapper mapper;

    @Transactional
    public String create(String community, AuthPrincipal actor, ServiceOrderCreateRequest input) {
        if (!REQUESTERS.contains(actor.roleKey())) throw new BizException(403,"当前岗位无权登记服务需求");
        if(input==null) throw new BizException("请填写服务需求");
        String elderId=clean(input.getElderId()), serviceType=clean(input.getServiceType()), priority=clean(input.getPriority());
        String note=clean(input.getNote()), requestKey=clean(input.getRequestKey()), scheduled=clean(input.getScheduledTime());
        if(elderId.isBlank() || elderId.length()>16) throw new BizException("请选择有效的老人档案");
        if(mapper.validServiceType(serviceType)==null) throw new BizException("请选择有效的服务类型");
        if(!Set.of("紧急","优先","常规").contains(priority)) throw new BizException("请选择有效的工单优先级");
        if(note.length()<4 || note.length()>500) throw new BizException("需求说明需为 4 至 500 个字符");
        if(requestKey.length()<16 || requestKey.length()>64) throw new BizException("请求标识无效，请关闭窗口后重试");
        if(!scheduled.isBlank()) validateScheduledTime(scheduled);
        Map<String,Object> elder=mapper.selectElderScope(elderId,community);
        if(elder==null) throw new BizException(404,"未找到当前授权社区内的老人档案");
        String id="SO"+UUID.randomUUID().toString().replace("-","").substring(0,14).toUpperCase();
        int inserted=mapper.createOrder(id,elderId,String.valueOf(elder.get("communityId")),serviceType,note,priority,scheduled.isBlank()?null:scheduled,actor.userId(),requestKey);
        String actualId=mapper.selectOrderIdByRequestKey(requestKey);
        if(actualId==null) throw new BizException("工单创建失败，请重试");
        if(inserted==1 && mapper.insertAction(actualId,"CREATE","新建","待审核",actor.userId(),actor.displayName(),null,null,null,null,note)!=1) throw new BizException("无法记录工单创建历史");
        return actualId;
    }

    public List<Map<String,Object>> elderCandidates(String community,String keyword,AuthPrincipal actor) {
        if(!MANAGERS.contains(actor.roleKey())) throw new BizException(403,"当前岗位无权登记服务需求");
        return mapper.elderCandidates(community,keyword==null?"":keyword.trim());
    }

    @Transactional
    public void apply(String id, String community, AuthPrincipal actor, ServiceOrderActionRequest input) {
        if (input == null) throw new BizException("请填写工单操作");
        String action = input.getAction() == null ? "" : input.getAction().trim().toUpperCase();
        String note = input.getNote() == null ? "" : input.getNote().trim();
        String requestedStaff = input.getStaffId() == null ? "" : input.getStaffId().trim();
        String contactTarget = clean(input.getContactTarget());
        String contactChannel = clean(input.getContactChannel());
        String contactOutcome = clean(input.getContactOutcome());
        if (note.length() < 4 || note.length() > 500) throw new BizException("处理说明需为 4 至 500 个字符");
        Map<String,Object> order = mapper.lockOrder(id, community);
        if (order == null) throw new BizException(404, "未找到当前授权范围内的工单");
        String from = String.valueOf(order.get("status"));
        String assigned = order.get("staffId") == null ? "" : String.valueOf(order.get("staffId"));
        String staffId = actor.staffId() == null ? "" : actor.staffId();
        String to;
        int changed;
        switch (action) {
            case "APPROVE" -> {
                if(!APPROVERS.contains(actor.roleKey())) throw new BizException(403,"仅社区管理员可审核服务需求");
                String creator=order.get("creatorId")==null?"":String.valueOf(order.get("creatorId"));
                if(actor.userId().equals(creator)) throw new BizException(403,"创建人不能审核自己登记的需求");
                to="待派单";
                changed="待审核".equals(from)?mapper.approve(id):0;
            }
            case "DISPATCH" -> {
                requireManager(actor);
                if ("personal".equals(actor.roleKey()) && actor.userId().equals(String.valueOf(order.get("creatorId")))) {
                    throw new BizException(403,"不能为自己登记的需求派单");
                }
                to = "待接单";
                if (!"待派单".equals(from) || requestedStaff.isBlank()) throw conflict();
                requireEligibleStaff(requestedStaff, String.valueOf(order.get("communityId")));
                staffId = requestedStaff;
                changed = mapper.dispatch(id, staffId);
            }
            case "REASSIGN" -> {
                requireManager(actor);
                to = "待接单";
                if (!Set.of("待接单", "已接单", "待回访").contains(from) || requestedStaff.isBlank()) throw conflict();
                requireEligibleStaff(requestedStaff, String.valueOf(order.get("communityId")));
                staffId = requestedStaff;
                changed = mapper.reassign(id, staffId);
            }
            case "REJECT" -> { requireOwner(actor, assigned); to="待派单"; changed="待接单".equals(from)?mapper.reject(id,staffId):0; staffId=assigned; }
            case "UNREACHABLE" -> {
                requireOwner(actor, assigned);
                if (!Set.of("老人本人","家属","紧急联系人").contains(contactTarget)) throw new BizException("请选择本次联系对象");
                if (!Set.of("电话","短信","上门").contains(contactChannel)) throw new BizException("请选择联系渠道");
                if (!Set.of("无人接听","拒绝接听","号码无效","未能找到本人").contains(contactOutcome)) throw new BizException("请选择联系结果");
                to="待回访";
                changed=Set.of("待接单","已接单").contains(from)?mapper.reportUnreachable(id,staffId):0;
            }
            case "RESCHEDULE" -> {
                requireManager(actor);
                String scheduled=clean(input.getScheduledTime());
                if (!Set.of("待派单","待接单","已接单","待回访").contains(from) || scheduled.isBlank()) throw new BizException("请选择有效的预约时间");
                validateScheduledTime(scheduled);
                to=from;
                changed=mapper.reschedule(id,scheduled);
            }
            case "ACCEPT" -> { requireOwner(actor, assigned); to="已接单"; changed="待接单".equals(from)?mapper.accept(id,staffId):0; }
            case "START" -> { requireOwner(actor, assigned); to="服务中"; changed="已接单".equals(from)?mapper.start(id,staffId):0; }
            case "COMPLETE" -> { requireOwner(actor, assigned); to="待确认"; changed="服务中".equals(from)?mapper.complete(id,staffId):0; }
            case "CONFIRM" -> {
                // 社区可以代确认；老人和已授权子女确认的是自己的服务，不能确认别人的工单。
                if (!canConfirm(actor, order)) throw new BizException(403, "只有老人、授权子女或社区管理员可以确认服务结果");
                to="已完成";
                changed="待确认".equals(from)?mapper.confirm(id):0;
            }
            case "CANCEL" -> { requireManager(actor); to="已取消"; if(!Set.of("待审核","待派单","待接单","已接单","待回访").contains(from)) throw conflict(); changed=mapper.cancel(id); }
            default -> throw new BizException("不支持的工单操作");
        }
        if (changed != 1) throw conflict();
        if (mapper.insertAction(id, action, from, to, actor.userId(), actor.displayName(), staffId.isBlank()?null:staffId, contactTarget.isBlank()?null:contactTarget, contactChannel.isBlank()?null:contactChannel, contactOutcome.isBlank()?null:contactOutcome, note) != 1) throw new BizException("无法记录工单操作历史");
    }

    public List<Map<String,Object>> availableStaff(String id, String community) {
        Map<String,Object> order=mapper.lockOrder(id,community);
        if(order==null) throw new BizException(404,"未找到当前授权范围内的工单");
        return mapper.availableStaff(String.valueOf(order.get("communityId")));
    }

    public List<Map<String,Object>> history(String id, String community, AuthPrincipal actor) {
        Map<String,Object> order=mapper.lockOrder(id,community);
        if(order==null) throw new BizException(404,"未找到当前授权范围内的工单");
        String assigned=order.get("staffId")==null?"":String.valueOf(order.get("staffId"));
        // 个人账号只能查看本人承接的工单；社区管理员可查看全部
if(!MANAGERS.contains(actor.roleKey()) && !(actor.staffId()!=null && actor.staffId().equals(assigned))) throw new BizException(403,"无权查看此工单记录");
        return mapper.history(id);
    }
    private void requireEligibleStaff(String staffId,String community) { if(mapper.lockEligibleStaff(staffId,community)==null) throw new BizException("只能派给本社区当前在岗的服务人员"); }
    private static void requireManager(AuthPrincipal actor) { if(!MANAGERS.contains(actor.roleKey())) throw new BizException(403,"当前岗位无权调度工单"); }
    private boolean canConfirm(AuthPrincipal actor, Map<String,Object> order) {
        if ("community_admin".equals(actor.roleKey())) return true;
        String elderId = String.valueOf(order.get("elderId"));
        if ("elder".equals(actor.roleKey())) return elderId.equals(mapper.selectUserElderId(actor.userId()));
        if ("family".equals(actor.roleKey())) return mapper.activeFamilyBinding(actor.userId(), elderId) != null;
        return false;
    }
    private static void requireOwner(AuthPrincipal actor,String assigned) { if(MANAGERS.contains(actor.roleKey())) return; if(actor.staffId()==null || !actor.staffId().equals(assigned)) throw new BizException(403,"仅当前承接该工单的个人账号可执行此操作"); }
    private static BizException conflict() { return new BizException(409,"工单状态已变化或当前状态不允许此操作，请刷新后重试"); }
    private static String clean(String value) { return value==null?"":value.trim(); }
    private static void validateScheduledTime(String value) {
        try { LocalDateTime scheduled=LocalDateTime.parse(value,DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); if(scheduled.isBefore(LocalDateTime.now())) throw new IllegalArgumentException(); }
        catch(Exception e) { throw new BizException("预约时间须为今天或之后的有效时间"); }
    }
}
