package com.eldercare.service;

import com.eldercare.common.Nums;
import com.eldercare.mapper.ElderChronicMapper;
import com.eldercare.mapper.ElderMapper;
import com.eldercare.mapper.HealthDailyStatMapper;
import com.eldercare.mapper.SysDictMapper;
import com.eldercare.mapper.VitalAbnormalMapper;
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
 * 健康指标分析
 */
@Service
@RequiredArgsConstructor
public class HealthService {

    private final ElderMapper elderMapper;
    private final ElderChronicMapper chronicMapper;
    private final HealthDailyStatMapper statMapper;
    private final VitalAbnormalMapper abnormalMapper;
    private final SysDictMapper dictMapper;

    /** 慢病配色（字典未覆盖的部分按固定色板轮转） */
    private static final String[] CHRONIC_COLORS = {
            "#e5544b", "#7a5bf0", "#f2a63b", "#12b0a4", "#2fb6e0", "#3a6ff0", "#e86fa8", "#8b96ab"
    };

    /** 健康指标总览 */
    public Map<String, Object> summary() {
        return summary(null);
    }

    public Map<String, Object> summary(String community) {
        Map<String, Object> agg = elderMapper.selectHealthAgg(community);
        Map<String, Object> flags = elderMapper.selectIndicatorFlags(community);
        int total = i(agg.get("totalElders"));

        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> dict : dictMapper.selectByType("indicator")) {
            String code = String.valueOf(dict.get("code"));
            Object flag = flags.get(code);
            int count = i(flag);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", code);
            item.put("name", dict.get("name"));
            item.put("unit", dict.get("extra"));
            item.put("color", dict.get("color"));
            item.put("count", count);
            item.put("rate", pct(count, total));
            items.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalElders", total);
        result.put("monitored", i(agg.get("monitored")));
        result.put("items", items);
        result.put("avgSystolic", r1(agg.get("avgSystolic")));
        result.put("avgDiastolic", r1(agg.get("avgDiastolic")));
        result.put("avgGlucose", r1(agg.get("avgGlucose")));
        result.put("avgHeartRate", r1(agg.get("avgHeartRate")));
        result.put("avgSpo2", r1(agg.get("avgSpo2")));
        result.put("abnormalPeople", i(agg.get("abnormalPeople")));
        result.put("uncontrolled", i(agg.get("uncontrolled")));
        return result;
    }

    /** 指标异常率日趋势 */
    public Map<String, Object> indicatorTrend(int days) {
        return indicatorTrend(days, null);
    }

    public Map<String, Object> indicatorTrend(int days, String community) {
        int span = days <= 0 ? 30 : Math.min(days, 90);
        List<Map<String, Object>> rows = statMapper.selectIndicatorTrend(span, community);

        // 按日期顺序聚合：day -> (indicatorKey -> rate)
        Map<String, Map<String, Object>> byDay = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String day = String.valueOf(row.get("day"));
            byDay.computeIfAbsent(day, k -> new LinkedHashMap<>())
                    .put(String.valueOf(row.get("k")), row.get("rate"));
        }

        List<String> dates = new ArrayList<>(byDay.keySet());
        List<Map<String, Object>> series = new ArrayList<>();
        for (Map<String, Object> dict : dictMapper.selectByType("indicator")) {
            String code = String.valueOf(dict.get("code"));
            List<Double> data = new ArrayList<>(dates.size());
            for (String day : dates) {
                Object v = byDay.get(day).get(code);
                data.add(v == null ? 0d : r1(v));
            }
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("key", code);
            s.put("name", dict.get("name"));
            s.put("color", dict.get("color"));
            s.put("unit", "%");
            s.put("data", data);
            series.add(s);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dates", dates);
        result.put("series", series);
        return result;
    }

    /** 年龄段画像 */
    public Map<String, Object> ageProfile() {
        return ageProfile(null);
    }

    public Map<String, Object> ageProfile(String community) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalElders", i(community == null ? elderMapper.selectTotal() : elderMapper.selectArchiveStats(community).get("total")));
        result.put("data", elderMapper.selectAgeProfile(community));
        return result;
    }

    /** 慢病构成 */
    public Map<String, Object> chronicDisease() {
        return chronicDisease(null);
    }

    public Map<String, Object> chronicDisease(String community) {
        List<Map<String, Object>> rows = chronicMapper.selectDistribution(community);
        long total = rows.stream().mapToLong(r -> i(r.get("value"))).sum();

        List<Map<String, Object>> list = new ArrayList<>();
        for (int idx = 0; idx < rows.size(); idx++) {
            Map<String, Object> row = rows.get(idx);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("value", i(row.get("value")));
            item.put("color", CHRONIC_COLORS[idx % CHRONIC_COLORS.length]);
            item.put("percent", pct(i(row.get("value")), total));
            list.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("list", list);
        result.put("multiChronic", chronicMapper.selectMultiChronic(community));
        result.put("managed", chronicMapper.selectManaged(community));
        return result;
    }

    /** 社区健康对比 */
    public Map<String, Object> communityCompare() {
        return communityCompare(null);
    }

    public Map<String, Object> communityCompare(String community) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("communities", elderMapper.selectCommunityCompare(community));
        return result;
    }

    /** 风险分层 + 高危关注名单 */
    public Map<String, Object> riskScore() {
        return riskScore(null);
    }

    public Map<String, Object> riskScore(String community) {
        List<Map<String, Object>> rows = elderMapper.selectRiskLevels(community);
        long total = rows.stream().mapToLong(r -> i(r.get("count"))).sum();

        List<Map<String, Object>> levels = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> level = new LinkedHashMap<>();
            level.put("name", row.get("name"));
            level.put("range", row.get("range"));
            level.put("color", row.get("color"));
            level.put("count", i(row.get("count")));
            level.put("percent", pct(i(row.get("count")), total));
            levels.add(level);
        }

        List<Map<String, Object>> watchList = new ArrayList<>();
        for (Map<String, Object> row : elderMapper.selectWatchList(6, community)) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.put("tags", splitTags(row.get("tags")));
            watchList.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("levels", levels);
        result.put("watchList", watchList);
        return result;
    }

    /** 指标异常明细 */
    public Map<String, Object> abnormalList(int size) {
        return abnormalList(size, null);
    }

    public Map<String, Object> abnormalList(int size, String community) {
        int limit = size <= 0 ? 60 : Math.min(size, 500);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", i(abnormalMapper.selectTotal(community)));
        result.put("list", abnormalMapper.selectAbnormalList(limit, community));
        return result;
    }

    /** GROUP_CONCAT 结果拆成数组，前端按数组渲染标签 */
    static List<String> splitTags(Object tags) {
        List<String> out = new ArrayList<>();
        if (tags == null) return out;
        for (String s : tags.toString().split(",")) {
            if (!s.isBlank()) out.add(s.trim());
        }
        return out;
    }

    /** 供总览复用的异常人群占比 */
    public double abnormalRate() {
        Map<String, Object> agg = elderMapper.selectHealthAgg(null);
        return pct(d(agg.get("abnormalPeople")), d(agg.get("totalElders")));
    }
}
