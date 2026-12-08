package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.dto.EmergencyActionRequest;
import com.eldercare.dto.HealthFollowupActionRequest;
import com.eldercare.dto.ServiceOrderActionRequest;
import com.eldercare.dto.ServiceOrderCreateRequest;
import com.eldercare.mapper.CareLoopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 给五个网页端用的读写门面。
 * 列表按登录身份裁剪；状态变更仍调用原有工单、随访和事件服务，这样关浏览器后记录还在库里。
 */
@Service
@RequiredArgsConstructor
public class CareLoopService {

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("MM-dd HH:mm");
    private static final Set<String> BINDING_SCOPES = Set.of("健康摘要", "告警通知", "服务协同", "住址", "电话", "原始体征");
    private static final Set<String> FAMILY_DEFAULT = Set.of("健康摘要", "告警通知", "服务协同");

    private final CareLoopMapper mapper;
    private final ServiceOrderWorkflowService orders;
    private final HealthFollowupService followups;
    private final EmergencyService emergencies;

    public Map<String, Object> workspace(AuthPrincipal actor) {
        List<String> elderIds = visibleElderIds(actor);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("role", actor.roleKey());
        body.put("selfElderId", "elder".equals(actor.roleKey()) ? mapper.selectUserElderId(actor.userId()) : "");
        body.put("selectedElderId", elderIds.isEmpty() ? "" : elderIds.get(0));
        body.put("updatedAt", LocalDateTime.now().format(CLOCK));
        body.put("elders", elders(actor, elderIds));
        body.put("bindings", elderIds.isEmpty() && !"family".equals(actor.roleKey())
                ? List.of()
                : maskBindings(actor, mapper.bindings("family".equals(actor.roleKey()) ? actor.userId() : null, elderIds)));
        body.put("followups", elderIds.isEmpty() ? List.of() : withFollowupTimeline(mapper.followups(elderIds)));
        body.put("orders", elderIds.isEmpty() ? List.of() : withOrderTimeline(mapper.ordersByElders(elderIds)));
        body.put("events", elderIds.isEmpty() ? List.of() : withEventTimeline(mapper.events(elderIds)));
        body.put("staff", staffOptions(actor, elderIds));
        return body;
    }

    public Map<String, Object> summary(AuthPrincipal actor, String communityId) {
        if (!"community_admin".equals(actor.roleKey())) {
            throw new BizException(403, "只有社区管理员可以查看社区汇总");
        }
        String community = normalizeCommunity(actor, communityId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("communityId", community == null ? "all" : community);
        body.put("elders", mapper.countElders(community));
        body.put("highRisk", mapper.countHighRisk(community));
        body.put("openOrders", mapper.countOpenOrders(community));
        body.put("openEvents", mapper.countOpenEvents(community));
        body.put("openFollowups", mapper.countOpenFollowups(community));
        body.put("pendingBindings", mapper.countPendingBindings(community));
        body.put("updatedAt", LocalDateTime.now().format(CLOCK));
        return body;
    }

    @Transactional
    public Map<String, Object> linkSelf(AuthPrincipal actor, String elderId) {
        if (!"elder".equals(actor.roleKey())) throw new BizException(403, "只有老人账号可以绑定自己的档案");
        String id = clean(elderId);
        if (mapper.selectElderExists(id) == null) throw new BizException("没有找到这个老人编号");
        if (mapper.selectOtherElderAccount(id, actor.userId()) != null) throw new BizException("这份档案已经绑定了其他老人账号");
        if (mapper.linkElderAccount(actor.userId(), id) != 1) throw new BizException("绑定档案失败");
        return Map.of("elderId", id, "message", "已绑定档案 " + id);
    }

    public Map<String, Object> createOrder(AuthPrincipal actor, Map<String, String> body) {
        String elderId = clean(body.get("elderId"));
        assertCanUseElder(actor, elderId);
        ServiceOrderCreateRequest request = new ServiceOrderCreateRequest();
        request.setElderId(elderId);
        request.setServiceType(clean(body.get("serviceType")));
        request.setPriority(blank(body.get("priority")) ? "常规" : clean(body.get("priority")));
        request.setNote(pad(body.get("note"), "服务需求说明"));
        request.setScheduledTime(clean(body.get("scheduledTime")));
        request.setRequestKey(clean(body.get("requestKey")));
        String community = String.valueOf(mapper.elderCommunity(elderId).get("communityId"));
        String id = orders.create(community, actor, request);
        return Map.of("id", id, "message", "需求已提交，编号 " + id);
    }

    public Map<String, Object> orderAction(AuthPrincipal actor, String orderId, Map<String, String> body) {
        String elderId = elderIdOfOrder(orderId, actor);
        String community = String.valueOf(mapper.elderCommunity(elderId).get("communityId"));
        ServiceOrderActionRequest request = new ServiceOrderActionRequest();
        request.setAction(clean(body.get("action")));
        request.setNote(pad(body.get("note"), "处理说明"));
        request.setStaffId(clean(body.get("staffId")));
        if ("UNREACHABLE".equalsIgnoreCase(request.getAction())) {
            request.setContactTarget(blank(body.get("contactTarget")) ? "老人本人" : clean(body.get("contactTarget")));
            request.setContactChannel(blank(body.get("contactChannel")) ? "电话" : clean(body.get("contactChannel")));
            request.setContactOutcome(blank(body.get("contactOutcome")) ? "无人接听" : clean(body.get("contactOutcome")));
        }
        orders.apply(orderId, community, actor, request);
        return Map.of("id", orderId, "message", "工单已更新");
    }

    @Transactional
    public Map<String, Object> submitFollowup(AuthPrincipal actor, long abnormalId, Map<String, String> body) {
        if (!Set.of("community_admin", "personal").contains(actor.roleKey()) || ("personal".equals(actor.roleKey()) && blank(actor.staffId()))) {
            throw new BizException(403, "只有工作人员或社区管理员可以提交随访");
        }
        String note = pad(body.get("note"), "随访处理说明");
        String community = communityOfFollowup(abnormalId, actor);
        // 一次提交按当前状态往下走，不能跳过核实、联系和开始随访。
        for (int step = 0; step < 6; step++) {
            String status = mapper.followupStatus(abnormalId);
            String action = nextFollowupAction(status, body);
            if (action == null) break;
            HealthFollowupActionRequest request = new HealthFollowupActionRequest();
            request.setAction(action);
            request.setNote(note);
            request.setContactTarget("本人");
            request.setReferralTo(clean(body.get("referralTo")));
            request.setNextFollowupDate(dateOnly(body.get("retestAt")));
            followups.apply(abnormalId, community, actor, request);
        }
        return Map.of("id", abnormalId, "message", "随访记录已保存");
    }

    @Transactional
    public Map<String, Object> createEvent(AuthPrincipal actor, Map<String, String> body) {
        String elderId = clean(body.get("elderId"));
        assertCanUseElder(actor, elderId);
        Map<String, Object> elder = mapper.elderCommunity(elderId);
        if (elder == null) throw new BizException("没有找到老人档案");
        String situation = blank(body.get("situation")) ? "身体不适" : clean(body.get("situation"));
        String level = Set.of("摔倒", "身体不适").contains(situation) ? "紧急" : "重要";
        String id = "EV" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase();
        mapper.insertEvent(id, "紧急呼叫按钮", level, String.valueOf(elder.get("communityId")), elderId, situation);
        mapper.insertEventReport(id, actor.userId(), actor.displayName(), pad(situation, "老人发起求助"));
        return Map.of("id", id, "message", "求助已提交，编号 " + id);
    }

    public Map<String, Object> eventAction(AuthPrincipal actor, String eventId, Map<String, String> body) {
        if ("elder".equals(actor.roleKey()) || "family".equals(actor.roleKey())) {
            throw new BizException(403, "处置动作由工作人员或社区管理员执行");
        }
        EmergencyActionRequest request = new EmergencyActionRequest();
        request.setAction(clean(body.get("action")));
        request.setNote(pad(body.get("note"), "事件处理说明"));
        request.setStaffId(clean(body.get("staffId")));
        String community = communityOfEvent(eventId, actor);
        emergencies.applyAction(eventId, community, actor, request);
        return Map.of("id", eventId, "message", "事件已更新");
    }

    @Transactional
    public Map<String, Object> requestBinding(AuthPrincipal actor, Map<String, Object> body) {
        if (!"family".equals(actor.roleKey())) throw new BizException(403, "只有子女账号可以申请绑定");
        String elderId = clean(String.valueOf(body.get("elderId")));
        if (mapper.selectElderExists(elderId) == null) throw new BizException("没有找到这个老人编号");
        if (mapper.openBinding(actor.userId(), elderId) != null) throw new BizException("已经有待审核或已生效的绑定");
        String relation = clean(String.valueOf(body.get("relation")));
        if (!Set.of("女儿", "儿子", "配偶", "邻居").contains(relation)) throw new BizException("请选择关系");
        String scopes = joinScopes(body.get("scopes"));
        String id = "B" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        mapper.insertBinding(id, actor.userId(), elderId, relation, scopes);
        return Map.of("id", id, "message", "绑定申请已提交，编号 " + id);
    }

    @Transactional
    public Map<String, Object> reviewBinding(AuthPrincipal actor, String id, Map<String, String> body) {
        if (!"community_admin".equals(actor.roleKey())) throw new BizException(403, "只有社区管理员可以审核绑定");
        Map<String, Object> row = mapper.lockBinding(id);
        if (row == null) throw new BizException("没有找到这条绑定申请");
        boolean pass = Boolean.parseBoolean(String.valueOf(body.get("pass")));
        String reason = clean(body.get("reason"));
        if (!pass && reason.length() < 2) throw new BizException("驳回必须填写原因");
        // 审核不能把授权扩大到住址、电话和原始体征，这些要单独申请。
        String scopes = String.valueOf(row.get("scopes"));
        String kept = filterScopes(scopes, FAMILY_DEFAULT);
        String status = pass ? "已生效" : "已驳回";
        String expires = pass ? (blank(body.get("expires")) ? "2027-12-31" : clean(body.get("expires"))) : null;
        if (mapper.reviewBinding(id, status, actor.userId(), expires, pass ? null : reason, kept) != 1) {
            throw new BizException(409, "这条申请已经处理过");
        }
        return Map.of("id", id, "message", pass ? "绑定已生效" : "已驳回该申请");
    }

    @Transactional
    public Map<String, Object> revokeBinding(AuthPrincipal actor, String id, String reason) {
        if (!"community_admin".equals(actor.roleKey())) throw new BizException(403, "只有社区管理员可以撤销授权");
        if (clean(reason).length() < 2) throw new BizException("请填写撤销原因");
        if (mapper.revokeBinding(id, clean(reason), actor.userId()) != 1) throw new BizException("只能撤销已生效的绑定");
        return Map.of("id", id, "message", "授权已撤销");
    }

    private List<String> visibleElderIds(AuthPrincipal actor) {
        if ("elder".equals(actor.roleKey())) {
            String elderId = mapper.selectUserElderId(actor.userId());
            return blank(elderId) ? List.of() : List.of(elderId);
        }
        if ("family".equals(actor.roleKey())) return mapper.activeElderIds(actor.userId());
        if ("personal".equals(actor.roleKey())) {
            String community = mapper.selectStaffCommunity(actor.staffId());
            if (blank(community)) return List.of();
            return mapper.elderIdsInCommunity(community, 30);
        }
        if ("community_admin".equals(actor.roleKey())) {
            if (actor.hasOrganizationScope() || actor.communityIds().isEmpty()) {
                return mapper.elderIdsInCommunity(null, 30);
            }
            List<String> ids = new ArrayList<>();
            for (String community : actor.communityIds()) ids.addAll(mapper.elderIdsInCommunity(community, 30));
            return ids;
        }
        return List.of();
    }

    private void assertCanUseElder(AuthPrincipal actor, String elderId) {
        if (blank(elderId) || mapper.selectElderExists(elderId) == null) throw new BizException("请选择有效的老人档案");
        if ("elder".equals(actor.roleKey()) && !elderId.equals(mapper.selectUserElderId(actor.userId()))) {
            throw new BizException(403, "只能操作本人档案");
        }
        if ("family".equals(actor.roleKey()) && !mapper.activeElderIds(actor.userId()).contains(elderId)) {
            throw new BizException(403, "只能操作已绑定并生效的老人");
        }
        if ("personal".equals(actor.roleKey())) {
            String community = mapper.selectStaffCommunity(actor.staffId());
            Map<String, Object> elder = mapper.elderCommunity(elderId);
            if (elder == null || community == null || !community.equals(String.valueOf(elder.get("communityId")))) {
                throw new BizException(403, "只能操作本社区老人");
            }
        }
    }

    private List<Map<String, Object>> elders(AuthPrincipal actor, List<String> ids) {
        if (ids.isEmpty()) return List.of();
        List<Map<String, Object>> rows = mapper.eldersByIds(ids);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            if ("family".equals(actor.roleKey()) && !scopeAllows(actor.userId(), String.valueOf(row.get("id")), "住址")) {
                item.put("address", "无查看权限");
            }
            item.put("vitals", vitalsOf(row, actor));
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> vitalsOf(Map<String, Object> elder, AuthPrincipal actor) {
        boolean raw = !"family".equals(actor.roleKey()) || scopeAllows(actor.userId(), String.valueOf(elder.get("id")), "原始体征");
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(vital("血压", raw ? elder.get("sbp") + " / " + elder.get("dbp") : "摘要", "mmHg", flag(elder.get("sbpAbn")) || flag(elder.get("dbpAbn")) ? "异常" : "正常"));
        list.add(vital("血糖", raw ? String.valueOf(elder.get("glu")) : "摘要", "mmol/L", flag(elder.get("gluAbn")) ? "异常" : "正常"));
        list.add(vital("心率", raw ? String.valueOf(elder.get("hr")) : "摘要", "bpm", flag(elder.get("hrAbn")) ? "异常" : "正常"));
        list.add(vital("血氧", raw ? String.valueOf(elder.get("spo2")) : "摘要", "%", flag(elder.get("spo2Abn")) ? "需要关注" : "正常"));
        return list;
    }

    private List<Map<String, Object>> withFollowupTimeline(List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            long id = Long.parseLong(String.valueOf(row.get("id")));
            row.put("timeline", mapper.followupActions(id).stream().map(this::toTimeline).toList());
            row.put("ruleVersion", "库内阈值");
            row.put("owner", "工作人员");
        }
        return rows;
    }

    private List<Map<String, Object>> withOrderTimeline(List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            row.put("timeline", mapper.orderActions(String.valueOf(row.get("id"))).stream().map(this::toTimeline).toList());
            row.put("assignee", row.get("staffName") == null ? "" : row.get("staffName"));
        }
        return rows;
    }

    private List<Map<String, Object>> withEventTimeline(List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            row.put("situation", row.get("result") == null ? row.get("typeName") : row.get("result"));
            row.put("timeline", mapper.eventActions(String.valueOf(row.get("id"))).stream().map(this::toTimeline).toList());
        }
        return rows;
    }

    private Map<String, Object> toTimeline(Map<String, Object> action) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("at", action.get("time"));
        item.put("title", String.valueOf(action.get("action")) + " → " + action.get("toStatus"));
        item.put("detail", action.get("note"));
        item.put("actor", action.get("actor"));
        return item;
    }

    private List<Map<String, Object>> maskBindings(AuthPrincipal actor, List<Map<String, Object>> rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("id"));
            item.put("elderId", row.get("elderId"));
            item.put("familyName", mapper.selectDisplayName(String.valueOf(row.get("familyUserId"))));
            item.put("relation", row.get("relationType"));
            item.put("scopes", List.of(String.valueOf(row.get("scopes")).split(",")));
            item.put("status", row.get("status"));
            item.put("reviewer", row.get("reviewerId"));
            item.put("reviewedAt", row.get("reviewedAt"));
            item.put("expires", row.get("expiresAt"));
            item.put("revokeReason", row.get("revokeReason"));
            item.put("appliedAt", row.get("appliedAt"));
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> staffOptions(AuthPrincipal actor, List<String> elderIds) {
        if (elderIds.isEmpty() || "elder".equals(actor.roleKey()) || "family".equals(actor.roleKey())) return List.of();
        String community = "personal".equals(actor.roleKey())
                ? mapper.selectStaffCommunity(actor.staffId())
                : String.valueOf(mapper.elderCommunity(elderIds.get(0)).get("communityId"));
        if (blank(community) || "null".equals(community)) return List.of();
        return mapper.onDutyStaff(community);
    }

    private String elderIdOfOrder(String orderId, AuthPrincipal actor) {
        for (String elderId : visibleElderIds(actor)) {
            for (Map<String, Object> order : mapper.ordersByElders(List.of(elderId))) {
                if (orderId.equals(String.valueOf(order.get("id")))) return elderId;
            }
        }
        throw new BizException(403, "无权操作这张工单");
    }

    private String communityOfFollowup(long abnormalId, AuthPrincipal actor) {
        for (String elderId : visibleElderIds(actor)) {
            for (Map<String, Object> row : mapper.followups(List.of(elderId))) {
                if (String.valueOf(abnormalId).equals(String.valueOf(row.get("id")))) {
                    return String.valueOf(mapper.elderCommunity(elderId).get("communityId"));
                }
            }
        }
        throw new BizException(403, "无权处理这条随访");
    }

    private String communityOfEvent(String eventId, AuthPrincipal actor) {
        for (String elderId : visibleElderIds(actor)) {
            for (Map<String, Object> row : mapper.events(List.of(elderId))) {
                if (eventId.equals(String.valueOf(row.get("id")))) {
                    return String.valueOf(mapper.elderCommunity(elderId).get("communityId"));
                }
            }
        }
        throw new BizException(403, "无权处理这个事件");
    }

    private String nextFollowupAction(String status, Map<String, String> body) {
        boolean refer = "是".equals(body.get("refer"));
        boolean retest = "是".equals(body.get("retest"));
        return switch (status) {
            case "待核实" -> "VERIFY";
            case "待联系" -> "CONTACT";
            case "已联系待随访" -> "START";
            case "随访中" -> refer ? "REFER" : retest ? "OBSERVE" : "RESOLVE";
            default -> null;
        };
    }

    private String normalizeCommunity(AuthPrincipal actor, String communityId) {
        if (blank(communityId) || "all".equals(communityId)) {
            return actor.hasOrganizationScope() ? null : actor.communityIds().stream().findFirst().orElse(null);
        }
        if (!actor.hasOrganizationScope() && !actor.communityIds().contains(communityId)) {
            throw new BizException(403, "不能查看未授权社区");
        }
        return communityId;
    }

    private boolean scopeAllows(String userId, String elderId, String scope) {
        Map<String, Object> binding = mapper.openBinding(userId, elderId);
        if (binding == null || !"已生效".equals(String.valueOf(binding.get("status")))) return false;
        return List.of(String.valueOf(binding.get("scopes")).split(",")).contains(scope);
    }

    private String joinScopes(Object raw) {
        List<String> values = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                String text = clean(String.valueOf(item));
                if (FAMILY_DEFAULT.contains(text)) values.add(text);
            }
        }
        if (values.isEmpty()) values.add("健康摘要");
        return String.join(",", values);
    }

    private String filterScopes(String raw, Set<String> allowed) {
        List<String> kept = new ArrayList<>();
        for (String item : String.valueOf(raw).split(",")) {
            if (allowed.contains(item) && BINDING_SCOPES.contains(item)) kept.add(item);
        }
        return kept.isEmpty() ? "健康摘要" : String.join(",", kept);
    }

    private Map<String, Object> vital(String label, String value, String unit, String status) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("label", label);
        item.put("value", "null".equals(value) ? "--" : value);
        item.put("unit", unit);
        item.put("status", status);
        item.put("time", "最近一次");
        item.put("note", "来自档案中的最近测量，不能代替诊断");
        item.put("tone", "异常".equals(status) ? "red" : "需要关注".equals(status) ? "amber" : "teal");
        item.put("icon", "health");
        return item;
    }

    private static boolean flag(Object value) { return value != null && !"0".equals(String.valueOf(value)) && !"false".equals(String.valueOf(value)); }
    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static boolean blank(String value) { return value == null || value.isBlank() || "null".equals(value); }
    private static String dateOnly(String value) {
        String text = clean(value);
        if (text.length() >= 10) return text.substring(0, 10);
        return "";
    }

    private static String pad(String value, String fallback) {
        String text = blank(value) ? fallback : value.trim();
        return text.length() >= 4 ? text : text + "（已补充说明）";
    }
}
