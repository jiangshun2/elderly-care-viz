package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.config.SlaProperties;
import com.eldercare.entity.NoticeDelivery;
import com.eldercare.mapper.EmergencyEventActionMapper;
import com.eldercare.mapper.EmergencyEventMapper;
import com.eldercare.mapper.NoticeDeliveryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 超时升级：把事件升级给机构负责人，并记录通知的送达与确认。
 * 未确认的升级会一直挂在负责人的待办里，避免「发了但没人管」。
 */
@Service
@RequiredArgsConstructor
public class EscalationService {

    private static final Set<String> CHANNELS = Set.of("站内", "电话", "短信");
    private static final Set<String> ACTIVE = Set.of("待响应", "已受理", "已派单", "处置中");
    private static final String TARGET_ROLE = "institution_manager";

    private final NoticeDeliveryMapper deliveryMapper;
    private final EmergencyEventMapper eventMapper;
    private final EmergencyEventActionMapper actionMapper;
    private final SlaProperties sla;
    private final AuditService auditService;

    @Transactional
    public Map<String, Object> escalateEvent(String eventId, String channel, String note, AuthPrincipal actor) {
        if (eventId == null || eventId.isBlank()) throw new BizException("请选择要升级的事件");
        String ch = channel == null ? "" : channel.trim();
        if (!CHANNELS.contains(ch)) throw new BizException("请选择通知渠道（站内/电话/短信）");
        String text = note == null ? "" : note.trim();
        if (text.length() < 4) throw new BizException("请填写升级原因（至少 4 个字）");
        if (text.length() > 200) throw new BizException("升级原因不超过 200 个字");

        Map<String, Object> event = eventMapper.selectEscalationTarget(eventId);
        if (event == null) throw new BizException(404, "事件不存在");
        String status = String.valueOf(event.get("status"));
        if (!ACTIVE.contains(status)) throw new BizException("事件已结束，无需升级");

        String communityId = String.valueOf(event.get("communityId"));
        if (!actor.hasOrganizationScope() && !actor.communityIds().contains(communityId)) {
            throw new BizException(403, "只能升级本人授权社区内的事件");
        }

        long overdueMinutes = overdueMinutes(event, status);
        if (overdueMinutes <= 0) throw new BizException("事件尚未超出响应时限，可直接在办理中处置");

        NoticeDelivery delivery = new NoticeDelivery();
        delivery.setBizType("emergency");
        delivery.setBizId(eventId);
        delivery.setCommunityId(communityId);
        delivery.setChannel(ch);
        delivery.setTargetRole(TARGET_ROLE);
        delivery.setTargetName("机构负责人（当班）");
        delivery.setSentBy(actor.userId());
        delivery.setSentByName(actor.displayName());
        delivery.setNote(text);
        deliveryMapper.insert(delivery);

        actionMapper.insertAction(eventId, "ESCALATE", status, status,
                actor.userId(), actor.displayName(), null,
                "升级通知[" + ch + "] → 机构负责人，已超时 " + overdueMinutes + " 分钟：" + text);

        auditService.record(actor, "ESCALATE", "emergency", "emergency_event", eventId, communityId,
                "升级[" + ch + "] 超时 " + overdueMinutes + " 分钟：" + text, null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", delivery.getId());
        result.put("overdueMinutes", overdueMinutes);
        result.put("targetRole", TARGET_ROLE);
        return result;
    }

    @Transactional
    public void acknowledge(long id, AuthPrincipal actor) {
        String targetRole = deliveryMapper.selectTargetRole(id);
        if (targetRole == null) throw new BizException(404, "升级记录不存在");
        if (!"platform_admin".equals(actor.roleKey()) && !targetRole.equals(actor.roleKey())) {
            throw new BizException(403, "只有接收岗位可以确认送达");
        }
        String communityId = deliveryMapper.selectCommunity(id);
        if (!actor.hasOrganizationScope() && communityId != null && !actor.communityIds().contains(communityId)) {
            throw new BizException(403, "只能确认本人授权社区内的升级");
        }
        if (deliveryMapper.selectAckAt(id) != null) return;
        deliveryMapper.acknowledge(id, actor.displayName());
    }

    public Map<String, Object> pending(String community, AuthPrincipal actor) {
        String role = "platform_admin".equals(actor.roleKey()) ? null : actor.roleKey();
        List<Map<String, Object>> list = deliveryMapper.selectPending(role, community);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", list.size());
        result.put("list", list);
        return result;
    }

    public int pendingCount(String community, String role) {
        Integer count = deliveryMapper.countPending(role, community);
        return count == null ? 0 : count;
    }

    private long overdueMinutes(Map<String, Object> event, String status) {
        if (!Set.of("待响应", "已受理", "已派单").contains(status)) return 0;
        LocalDateTime reportAt = toLocal(event.get("reportTime"));
        LocalDateTime acceptAt = toLocal(event.get("acceptTime"));
        LocalDateTime arriveAt = toLocal(event.get("arriveTime"));
        if (reportAt == null) return 0;
        SlaProperties.Level level = sla.levelOf(String.valueOf(event.get("levelName")));
        LocalDateTime deadline = acceptAt == null
                ? reportAt.plusMinutes(level.getAcceptMinutes())
                : (arriveAt == null ? reportAt.plusMinutes(level.getArriveMinutes()) : null);
        if (deadline == null) return 0;
        long minutes = Duration.between(deadline, LocalDateTime.now()).toMinutes();
        return Math.max(minutes, 0);
    }

    private LocalDateTime toLocal(Object value) {
        if (value instanceof LocalDateTime local) return local;
        if (value instanceof Timestamp ts) return ts.toLocalDateTime();
        return null;
    }
}
