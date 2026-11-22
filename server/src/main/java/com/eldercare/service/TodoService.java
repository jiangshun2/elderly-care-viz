package com.eldercare.service;

import com.eldercare.config.SlaProperties;
import com.eldercare.mapper.TodoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** 待办与超时汇总，供驾驶舱待办入口和超时预警使用。 */
@Service
@RequiredArgsConstructor
public class TodoService {

    private final TodoMapper todoMapper;
    private final SlaProperties sla;
    private final EscalationService escalationService;

    public Map<String, Object> summary(String community, String roleKey) {
        SlaProperties.Level urgent = sla.getEmergency().getUrgent();
        SlaProperties.Level important = sla.getEmergency().getImportant();
        SlaProperties.Level general = sla.getEmergency().getGeneral();

        Map<String, Object> emergency = numberize(todoMapper.selectEmergencyTodo(community,
                urgent.getAcceptMinutes(), important.getAcceptMinutes(), general.getAcceptMinutes(),
                urgent.getArriveMinutes(), important.getArriveMinutes(), general.getArriveMinutes()));
        Map<String, Object> orders = numberize(todoMapper.selectOrderTodo(community,
                sla.getOrder().getPendingDispatchMinutes(), sla.getOrder().getPendingAcceptMinutes()));
        Map<String, Object> followup = numberize(todoMapper.selectFollowupTodo(community,
                sla.getFollowup().getOverdueGraceDays()));

        int pending = i(emergency.get("pending")) + i(orders.get("pending")) + i(followup.get("pending"));
        int overdue = i(emergency.get("overdue")) + i(orders.get("overdue")) + i(followup.get("overdue"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("community", community == null ? "" : community);
        result.put("generatedAt", LocalDateTime.now().withNano(0).toString());
        result.put("pending", pending);
        result.put("overdue", overdue);
        result.put("emergency", emergency);
        result.put("orders", orders);
        result.put("followup", followup);
        String role = "community_admin".equals(roleKey) ? null : roleKey;
        Map<String, Object> escalations = new LinkedHashMap<>();
        escalations.put("pendingAck", escalationService.pendingCount(community, role));
        result.put("escalations", escalations);
        result.put("sla", slaOf(urgent, important, general));
        return result;
    }

    private Map<String, Object> slaOf(SlaProperties.Level urgent, SlaProperties.Level important, SlaProperties.Level general) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("紧急", Map.of("受理", urgent.getAcceptMinutes(), "到场", urgent.getArriveMinutes()));
        map.put("重要", Map.of("受理", important.getAcceptMinutes(), "到场", important.getArriveMinutes()));
        map.put("一般", Map.of("受理", general.getAcceptMinutes(), "到场", general.getArriveMinutes()));
        map.put("待派单", sla.getOrder().getPendingDispatchMinutes());
        map.put("待接单", sla.getOrder().getPendingAcceptMinutes());
        return map;
    }

    private Map<String, Object> numberize(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (row != null) {
            row.forEach((k, v) -> out.put(k, i(v)));
        }
        return out;
    }

    private int i(Object v) {
        return v == null ? 0 : ((Number) v).intValue();
    }
}
