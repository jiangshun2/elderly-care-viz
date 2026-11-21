package com.eldercare.service;

import com.eldercare.mapper.CommunityMapper;
import com.eldercare.mapper.EmergencyEventMapper;
import com.eldercare.mapper.ServiceOrderMapper;
import com.eldercare.mapper.StaffMapper;
import com.eldercare.mapper.StaffSkillMapper;
import com.eldercare.mapper.SysDictMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.eldercare.common.Nums.d;
import static com.eldercare.common.Nums.i;
import static com.eldercare.common.Nums.pct;
import static com.eldercare.common.Nums.r1;

/**
 * 人员分布与响应
 */
@Service
@RequiredArgsConstructor
public class StaffService {

    private final StaffMapper staffMapper;
    private final StaffSkillMapper skillMapper;
    private final CommunityMapper communityMapper;
    private final ServiceOrderMapper orderMapper;
    private final EmergencyEventMapper eventMapper;
    private final SysDictMapper dictMapper;
    private final EmergencyService emergencyService;

    /** 岗位构成用于散点第三维（点大小） */
    private static final List<String> ROLE_ORDER = List.of(
            "护理员", "社区社工", "康复治疗师", "家庭医生", "急救员", "协调调度员");

    /** 人员总览 */
    public Map<String, Object> overview() {
        return overview(null);
    }

    public Map<String, Object> overview(String communityFilter) {
        Map<String, Object> agg = staffMapper.selectSummary(communityFilter);
        int total = i(agg.get("total"));
        int onDuty = i(agg.get("onDuty"));

        // 岗位构成
        List<Map<String, Object>> roles = new ArrayList<>();
        for (Map<String, Object> row : staffMapper.selectRoleDistribution(communityFilter)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("color", row.get("color"));
            item.put("base", i(row.get("cnt")));
            item.put("value", i(row.get("cnt")));
            item.put("percent", pct(i(row.get("cnt")), total));
            roles.add(item);
        }

        // 岗位负荷：产能按人均日承载 8 单折算 30 天
        Map<String, Object> colorMap = new LinkedHashMap<>();
        for (Map<String, Object> row : staffMapper.selectRoleDistribution(communityFilter)) {
            colorMap.put(String.valueOf(row.get("name")), row.get("color"));
        }
        List<Map<String, Object>> workload = new ArrayList<>();
        for (Map<String, Object> row : staffMapper.selectRoleWorkload(communityFilter)) {
            String role = String.valueOf(row.get("name"));
            int staffCnt = i(row.get("staffCnt"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", role);
            item.put("color", colorMap.get(role));
            item.put("capacity", staffCnt * 30 * 8);
            item.put("load", i(row.get("load")));
            workload.add(item);
        }

        int orders30d = i(orderMapper.selectLast30DaysCount(communityFilter));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("onDuty", onDuty);
        // 团队平均响应取紧急事件台账口径，避免与数据驾驶舱的 KPI 出现两个数字
        result.put("avgResponse", emergencyService.avgResponse(communityFilter));
        result.put("reachRate", emergencyService.meetRate(communityFilter));
        result.put("avgOrdersPerDay", onDuty == 0 ? 0d : r1(orders30d * 1.0 / onDuty / 30));
        result.put("avgSatisfaction", r1(agg.get("avgSatisfaction")));
        result.put("avgRadius", i(communityMapper.selectAvgRadius(communityFilter)));
        result.put("roles", roles);
        result.put("workload", workload);
        return result;
    }

    /** 社区人员配置 */
    public Map<String, Object> distribution() {
        return distribution(null);
    }

    public Map<String, Object> distribution(String communityFilter) {
        List<Map<String, Object>> communities = new ArrayList<>();
        for (Map<String, Object> row : staffMapper.selectDistribution(communityFilter)) {
            int staff = i(row.get("staff"));
            int need = Math.max(1, i(row.get("need")));
            int onDuty = i(row.get("onDuty"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("staff", staff);
            item.put("need", need);
            item.put("gap", staff - need);
            item.put("onDuty", onDuty);
            item.put("avgResponse", r1(row.get("avgResponse")));
            // 覆盖率封顶 100%，否则超配社区会把折线顶出坐标轴
            item.put("coverage", Math.min(100d, pct(onDuty, need)));
            communities.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("communities", communities);
        return result;
    }

    /** 响应时长箱线图 + 阈值 + 月度趋势 */
    public Map<String, Object> responseTime() {
        return responseTime(null);
    }

    public Map<String, Object> responseTime(String communityFilter) {
        Map<String, List<Double>> byCommunity = new LinkedHashMap<>();
        for (Map<String, Object> row : eventMapper.selectResponseValues(communityFilter)) {
            String name = String.valueOf(row.get("name"));
            byCommunity.computeIfAbsent(name, k -> new ArrayList<>()).add(d(row.get("v")));
        }

        List<String> categories = new ArrayList<>();
        List<List<Double>> boxData = new ArrayList<>();
        for (Map<String, Object> community : communityMapper.selectBaseList()) {
            if (communityFilter != null && !communityFilter.isBlank() && !communityFilter.equals(community.get("name"))) continue;
            String name = String.valueOf(community.get("name"));
            categories.add(name);
            List<Double> values = byCommunity.getOrDefault(name, List.of());
            boxData.add(box(values));
        }

        List<Map<String, Object>> thresholds = new ArrayList<>();
        thresholds.add(threshold("5分钟内到达", 5, "#28a86b"));
        thresholds.add(threshold("10分钟内到达", 10, "#f2a63b"));
        thresholds.add(threshold("15分钟内到达", 15, "#e5544b"));

        List<Map<String, Object>> trend = new ArrayList<>();
        for (Map<String, Object> row : eventMapper.selectMonthlyResponse(communityFilter)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", row.get("month"));
            item.put("value", r1(row.get("value")));
            trend.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("categories", categories);
        result.put("boxData", boxData);
        result.put("thresholds", thresholds);
        result.put("trend", trend);
        return result;
    }

    private Map<String, Object> threshold(String name, int value, String color) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        item.put("color", color);
        return item;
    }

    /**
     * 计算箱线图五分位 [min, Q1, median, Q3, max]，采用线性插值分位法。
     * MySQL 8 没有 PERCENTILE_CONT，放在 Java 侧算比窗口函数更直观。
     */
    private List<Double> box(List<Double> values) {
        List<Double> out = new ArrayList<>(5);
        if (values.isEmpty()) {
            for (int i = 0; i < 5; i++) out.add(0d);
            return out;
        }
        List<Double> sorted = new ArrayList<>(values);
        sorted.sort(Double::compareTo);
        out.add(r1(sorted.get(0)));
        out.add(quantile(sorted, 0.25));
        out.add(quantile(sorted, 0.5));
        out.add(quantile(sorted, 0.75));
        out.add(r1(sorted.get(sorted.size() - 1)));
        return out;
    }

    private double quantile(List<Double> sorted, double p) {
        if (sorted.size() == 1) return r1(sorted.get(0));
        double idx = (sorted.size() - 1) * p;
        int lo = (int) Math.floor(idx);
        int hi = (int) Math.ceil(idx);
        double frac = idx - lo;
        return r1(sorted.get(lo) * (1 - frac) + sorted.get(hi) * frac);
    }

    /** 负荷-满意度散点 */
    public Map<String, Object> loadSatisfaction() {
        return loadSatisfaction(null);
    }

    public Map<String, Object> loadSatisfaction(String communityFilter) {
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : staffMapper.selectLoadSatisfaction(communityFilter)) {
            String role = String.valueOf(row.get("role"));
            int roleIdx = ROLE_ORDER.indexOf(role) + 1;
            List<Object> value = new ArrayList<>(3);
            value.add(r1(row.get("load")));
            value.add(r1(row.get("satisfaction")));
            value.add(roleIdx <= 0 ? 1 : roleIdx);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("value", value);
            item.put("community", row.get("community"));
            item.put("role", role);
            data.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", data);
        return result;
    }

    /** 技能雷达 */
    public Map<String, Object> skillRadar() {
        return skillRadar(null);
    }

    public Map<String, Object> skillRadar(String communityFilter) {
        List<String> indicators = List.of("应急处置", "康复护理", "慢病管理", "心理疏导", "沟通协调", "家政照护");

        // role -> indicator -> score
        Map<String, Map<String, Double>> bucket = new LinkedHashMap<>();
        for (Map<String, Object> row : skillMapper.selectSkillAvg(communityFilter)) {
            bucket.computeIfAbsent(String.valueOf(row.get("role")), k -> new LinkedHashMap<>())
                    .put(String.valueOf(row.get("indicator")), d(row.get("score")));
        }

        Map<String, Object> colorMap = new LinkedHashMap<>();
        for (Map<String, Object> dict : dictMapper.selectByType("staff_role")) {
            colorMap.put(String.valueOf(dict.get("name")), dict.get("color"));
        }

        List<Map<String, Object>> series = new ArrayList<>();
        for (String role : ROLE_ORDER.subList(0, 5)) {
            Map<String, Double> scores = bucket.get(role);
            if (scores == null) continue;
            List<Double> data = new ArrayList<>();
            for (String indicator : indicators) {
                data.add(r1(scores.getOrDefault(indicator, 0d)));
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", role);
            item.put("color", colorMap.get(role));
            item.put("data", data);
            series.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("roles", ROLE_ORDER.subList(0, 5));
        result.put("indicators", indicators);
        result.put("series", series);
        return result;
    }

    /** 人员档案列表 */
    public Map<String, Object> staffList(int size) {
        return staffList(size, null);
    }

    public Map<String, Object> staffList(int size, String communityFilter) {
        int limit = size <= 0 ? 50 : Math.min(size, 500);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", i(staffMapper.selectSummary(communityFilter).get("total")));
        result.put("list", staffMapper.selectStaffList(limit, communityFilter));
        return result;
    }

}
