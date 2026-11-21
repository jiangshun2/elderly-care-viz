package com.eldercare.service;

import com.eldercare.mapper.EmergencyEventMapper;
import com.eldercare.mapper.EmergencyEventActionMapper;
import com.eldercare.mapper.SysDictMapper;
import com.eldercare.config.SlaProperties;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.dto.EmergencyActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.eldercare.common.Nums.i;
import static com.eldercare.common.Nums.pct;
import static com.eldercare.common.Nums.r1;

/**
 * 紧急事件监测
 */
@Service
@RequiredArgsConstructor
public class EmergencyService {

    private final EmergencyEventMapper eventMapper;
    private final EmergencyEventActionMapper actionMapper;
    private final SysDictMapper dictMapper;
    private final SlaProperties sla;

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Transactional
    public void applyAction(String eventId, String communityId, AuthPrincipal actor, EmergencyActionRequest input) {
        String action = input == null || input.getAction() == null ? "" : input.getAction().trim().toUpperCase();
        String note = input == null || input.getNote() == null ? "" : input.getNote().trim();
        String staffId = input == null || input.getStaffId() == null ? null : input.getStaffId().trim();
        if (note.length() < 4 || note.length() > 500) throw new BizException("处理说明需为 4 至 500 个字符");

        Map<String, Object> event = eventMapper.selectWorkflowEventForUpdate(eventId);
        if (event == null || (communityId != null && !communityId.isBlank()
                && !communityId.equals(String.valueOf(event.get("communityId"))))) {
            throw new BizException(404, "未找到当前授权范围内的事件");
        }
        String fromStatus = String.valueOf(event.get("status"));
        String toStatus;
        int changed;
        switch (action) {
            case "ACCEPT" -> {
                toStatus = "已受理";
                changed = "待响应".equals(fromStatus) ? eventMapper.acceptEvent(eventId) : 0;
            }
            case "DISPATCH" -> {
                toStatus = "已派单";
                if (!"已受理".equals(fromStatus) || staffId == null || staffId.isBlank()) {
                    changed = 0;
                } else if (eventMapper.lockAvailableResponder(staffId, String.valueOf(event.get("communityId"))) == null) {
                    throw new BizException("只能派给本社区当前在岗的服务人员");
                } else {
                    changed = eventMapper.dispatchEvent(eventId, staffId);
                }
            }
            case "ARRIVE" -> {
                toStatus = "处置中";
                changed = "已派单".equals(fromStatus) ? eventMapper.arriveEvent(eventId) : 0;
            }
            case "CLOSE" -> {
                toStatus = "已结案";
                changed = "处置中".equals(fromStatus) ? eventMapper.closeEvent(eventId, note) : 0;
            }
            case "FALSE_ALARM" -> {
                toStatus = "误报";
                changed = Set.of("待响应", "已受理").contains(fromStatus)
                        ? eventMapper.divertEvent(eventId, fromStatus, toStatus, note) : 0;
            }
            case "DUPLICATE" -> {
                toStatus = "重复事件";
                changed = Set.of("待响应", "已受理").contains(fromStatus)
                        ? eventMapper.divertEvent(eventId, fromStatus, toStatus, note) : 0;
            }
            default -> throw new BizException("不支持的事件处置操作");
        }
        if (changed != 1) throw new BizException(409, "事件状态已变化或当前状态不允许此操作，请刷新后重试");
        if (actionMapper.insertAction(eventId, action, fromStatus, toStatus, actor.userId(), actor.displayName(), staffId, note) != 1) {
            throw new BizException("无法记录事件操作历史");
        }
    }

    public List<Map<String, Object>> availableResponders(String eventId, String communityId) {
        Map<String, Object> event = eventMapper.selectWorkflowEvent(eventId, communityId);
        if (event == null) throw new BizException(404, "未找到当前授权范围内的事件");
        return eventMapper.selectAvailableResponders(String.valueOf(event.get("communityId")));
    }

    public List<Map<String, Object>> actionHistory(String eventId, String communityId) {
        Map<String, Object> event = eventMapper.selectWorkflowEvent(eventId, communityId);
        if (event == null) throw new BizException(404, "未找到当前授权范围内的事件");
        return actionMapper.selectHistory(eventId);
    }

    /** 事件总览 */
    public Map<String, Object> overview() {
        return overview(null);
    }

    public Map<String, Object> overview(String community) {
        Map<String, Object> agg = eventMapper.selectSummary(community);
        List<Map<String, Object>> typeRows = eventMapper.selectTypeDistribution(community);
        int totalValue = typeRows.stream().mapToInt(r -> i(r.get("value"))).sum();

        List<Map<String, Object>> types = new ArrayList<>();
        for (Map<String, Object> row : typeRows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("color", row.get("color"));
            item.put("percent", pct(i(row.get("value")), totalValue));
            types.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("today", i(agg.get("today")));
        result.put("month", i(agg.get("monthCnt")));
        result.put("pending", i(agg.get("pending")));
        result.put("handled", i(agg.get("handled")));
        result.put("avgResponse", r1(agg.get("avgResponse")));
        result.put("avgHandle", r1(agg.get("avgHandle")));
        result.put("successRate", r1(agg.get("successRate")));
        result.put("types", types);
        return result;
    }

    /** 月度事件类型分布 */
    public Map<String, Object> typeDist(int months) {
        return typeDist(months, null);
    }

    public Map<String, Object> typeDist(int months, String community) {
        int span = months <= 0 ? 6 : Math.min(months, 12);
        List<Map<String, Object>> rows = eventMapper.selectMonthlyType(span, community);

        List<String> monthList = new ArrayList<>();
        YearMonth cursor = YearMonth.now();
        for (int i = span - 1; i >= 0; i--) {
            monthList.add(cursor.minusMonths(i).format(MONTH_FMT));
        }

        // 类型 -> 月份 -> 数量
        Map<String, Map<String, Integer>> bucket = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            bucket.computeIfAbsent(String.valueOf(row.get("name")), k -> new LinkedHashMap<>())
                    .put(String.valueOf(row.get("month")), i(row.get("cnt")));
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> dict : dictMapper.selectByType("emergency_type")) {
            String name = String.valueOf(dict.get("name"));
            Map<String, Integer> byMonth = bucket.get(name);
            if (byMonth == null) continue;
            List<Integer> data = new ArrayList<>();
            for (String month : monthList) {
                data.add(byMonth.getOrDefault(month, 0));
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", name);
            item.put("color", dict.get("color"));
            item.put("current", data.isEmpty() ? 0 : data.get(data.size() - 1));
            item.put("data", data);
            list.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("months", monthList);
        result.put("list", list);
        return result;
    }

    /** 24 小时高发时段 */
    public Map<String, Object> hourDist() {
        return hourDist(null);
    }

    public Map<String, Object> hourDist(String community) {
        Map<Integer, Integer> counter = new LinkedHashMap<>();
        for (Map<String, Object> row : eventMapper.selectHourDistribution(community)) {
            counter.put(i(row.get("hr")), i(row.get("cnt")));
        }

        int windowDays = 90;
        List<String> hours = new ArrayList<>();
        List<Double> data = new ArrayList<>();
        int[] hourly = new int[24];
        for (int h = 0; h < 24; h++) {
            hours.add(String.format("%02d:00", h));
            hourly[h] = counter.getOrDefault(h, 0);
            data.add(r1(hourly[h] * 1.0 / windowDays));
        }

        // 取 3 小时滑动窗口峰值
        int bestStart = 0;
        int bestSum = -1;
        for (int h = 0; h < 24; h++) {
            int sum = hourly[h] + hourly[(h + 1) % 24] + hourly[(h + 2) % 24];
            if (sum > bestSum) {
                bestSum = sum;
                bestStart = h;
            }
        }
        String peak = String.format("%02d:00-%02d:00", bestStart, (bestStart + 2) % 24);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hours", hours);
        result.put("data", data);
        result.put("peak", peak);
        return result;
    }

    /** 处置漏斗 */
    public Map<String, Object> funnel() {
        return funnel(null);
    }

    public Map<String, Object> funnel(String community) {
        Map<String, Object> agg = eventMapper.selectFunnel(community);

        List<Map<String, Object>> stages = new ArrayList<>();
        stages.add(stage("设备/人工上报", i(agg.get("reported"))));
        stages.add(stage("平台受理确认", i(agg.get("accepted"))));
        stages.add(stage("智能派单", i(agg.get("dispatched"))));
        stages.add(stage("救援人员到达", i(agg.get("arrived"))));
        stages.add(stage("现场处置完成", i(agg.get("finished"))));

        List<Map<String, Object>> avgSteps = new ArrayList<>();
        avgSteps.add(stage("上报→受理", r1(agg.get("reportToAccept"))));
        avgSteps.add(stage("受理→派单", r1(agg.get("acceptToDispatch"))));
        avgSteps.add(stage("派单→到达", r1(agg.get("dispatchToArrive"))));
        avgSteps.add(stage("到达→处置完成", r1(agg.get("arriveToFinish"))));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stages", stages);
        result.put("avgSteps", avgSteps);
        return result;
    }

    private Map<String, Object> stage(String name, Object value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    /** 响应时长趋势 */
    public Map<String, Object> responseTrend(int days) {
        return responseTrend(days, null);
    }

    public Map<String, Object> responseTrend(int days, String community) {
        int span = days <= 0 ? 30 : Math.min(days, 90);
        List<Map<String, Object>> rows = eventMapper.selectResponseTrend(span, community);

        List<String> dates = new ArrayList<>();
        List<Object> responseTime = new ArrayList<>();
        List<Object> handleTime = new ArrayList<>();
        List<Integer> count = new ArrayList<>();
        List<Object> meetRate = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            dates.add(String.valueOf(row.get("day")));
            responseTime.add(r1(row.get("responseTime")));
            handleTime.add(r1(row.get("handleTime")));
            count.add(i(row.get("count")));
            meetRate.add(r1(row.get("meetRate")));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dates", dates);
        result.put("responseTime", responseTime);
        result.put("handleTime", handleTime);
        result.put("count", count);
        result.put("meetRate", meetRate);
        return result;
    }

    /** 实时事件台账 */
    public Map<String, Object> eventList(int size) {
        return eventList(size, null);
    }

    public Map<String, Object> eventList(int size, String community) {
        int limit = size <= 0 ? 40 : Math.min(size, 500);
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> list = eventMapper.selectEventList(limit, community);
        int overdueCount = 0;
        for (Map<String, Object> row : list) {
            Map<String, Object> overdue = overdueOf(row);
            row.remove("reportAt");
            row.remove("acceptAt");
            row.remove("arriveAt");
            row.putAll(overdue);
            if (Boolean.TRUE.equals(overdue.get("overdue"))) overdueCount += 1;
        }
        result.put("total", i(eventMapper.selectEventCount(community)));
        result.put("overdueCount", overdueCount);
        result.put("list", list);
        return result;
    }

    /**
     * 按等级 SLA 判定当前事件是否超时：
     * 未受理看「受理时限」，已受理未到场看「到场时限」；两者都满足则不算超时。
     */
    private Map<String, Object> overdueOf(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("overdue", false);
        out.put("overdueMinutes", 0);
        String status = String.valueOf(row.get("status"));
        if (!Set.of("待响应", "已受理", "已派单").contains(status)) return out;

        LocalDateTime reportAt = toLocal(row.get("reportAt"));
        LocalDateTime acceptAt = toLocal(row.get("acceptAt"));
        LocalDateTime arriveAt = toLocal(row.get("arriveAt"));
        if (reportAt == null) return out;

        SlaProperties.Level level = sla.levelOf(String.valueOf(row.get("level")));
        LocalDateTime deadline = acceptAt == null
                ? reportAt.plusMinutes(level.getAcceptMinutes())
                : (arriveAt == null ? reportAt.plusMinutes(level.getArriveMinutes()) : null);
        if (deadline == null) return out;

        long minutes = Duration.between(deadline, LocalDateTime.now()).toMinutes();
        out.put("overdue", minutes > 0);
        out.put("overdueMinutes", minutes > 0 ? minutes : 0);
        return out;
    }

    private LocalDateTime toLocal(Object value) {
        if (value instanceof LocalDateTime local) return local;
        if (value instanceof Timestamp ts) return ts.toLocalDateTime();
        return null;
    }

    /** 供 KPI 复用：平均响应时长与达标率 */
    public double avgResponse() {
        return avgResponse(null);
    }

    public double avgResponse(String community) {
        Double v = eventMapper.selectAvgResponse30d(community);
        return v == null ? 0d : r1(v);
    }

    public double meetRate() {
        return meetRate(null);
    }

    public double meetRate(String community) {
        Map<String, Object> agg = eventMapper.selectSummary(community);
        return r1(agg.get("meetRate"));
    }

    public int todayCount() {
        return todayCount(null);
    }

    public int todayCount(String community) {
        Map<String, Object> agg = eventMapper.selectSummary(community);
        return i(agg.get("today"));
    }

    /** Opaque change marker for SSE clients; event details stay behind the normal authorized data API. */
    public String latestEventMarker() {
        return eventMapper.selectLatestEventMarker();
    }
}
