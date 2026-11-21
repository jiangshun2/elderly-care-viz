package com.eldercare.service;

import com.eldercare.common.Nums;
import com.eldercare.mapper.ServiceOrderMapper;
import com.eldercare.mapper.ServiceReviewMapper;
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
 * 服务需求分析
 */
@Service
@RequiredArgsConstructor
public class ServiceStatService {

    private final ServiceOrderMapper orderMapper;
    private final ServiceReviewMapper reviewMapper;
    private final SysDictMapper dictMapper;

    private static final String[] HOUR_SLOTS = {"06", "08", "10", "12", "14", "16", "18", "20"};
    private static final int[] HOUR_VALUES = {6, 8, 10, 12, 14, 16, 18, 20};
    private static final String[] WEEKDAYS = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    /** 服务总览 */
    public Map<String, Object> summary() {
        return summary(null);
    }

    public Map<String, Object> summary(String community) {
        Map<String, Object> agg = orderMapper.selectSummary(community);
        List<Map<String, Object>> typeRows = orderMapper.selectTypeSummary(community);

        List<Map<String, Object>> types = new ArrayList<>();
        int totalValue = typeRows.stream().mapToInt(r -> i(r.get("value"))).sum();
        for (Map<String, Object> row : typeRows) {
            int value = i(row.get("value"));
            int prev = i(row.get("prev"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("color", row.get("color"));
            item.put("base", value);
            item.put("value", value);
            item.put("percent", pct(value, totalValue));
            item.put("monthCount", value);
            item.put("growth", prev == 0 ? 0d : r1((value - prev) * 100.0 / prev));
            types.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("today", i(agg.get("today")));
        result.put("total", i(agg.get("total")));
        result.put("monthTotal", i(agg.get("monthTotal")));
        result.put("satisfiedRate", r1(reviewMapper.selectSatisfiedRate(community)));
        result.put("avgDuration", r1(agg.get("avgDuration")));
        result.put("pending", i(agg.get("pending")));
        result.put("types", types);
        return result;
    }

    /** 需求-供给日趋势 */
    public Map<String, Object> demandTrend(int days) {
        return demandTrend(days, null);
    }

    public Map<String, Object> demandTrend(int days, String community) {
        int span = days <= 0 ? 30 : Math.min(days, 90);
        List<Map<String, Object>> rows = orderMapper.selectDailyTrend(span, community);

        List<String> dates = new ArrayList<>();
        List<Integer> demand = new ArrayList<>();
        List<Integer> supply = new ArrayList<>();
        List<Integer> unsatisfied = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            int dm = i(row.get("demand"));
            int sp = i(row.get("supply"));
            dates.add(String.valueOf(row.get("day")));
            demand.add(dm);
            supply.add(sp);
            unsatisfied.add(Math.max(0, dm - sp));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dates", dates);
        result.put("demand", demand);
        result.put("supply", supply);
        result.put("unsatisfied", unsatisfied);
        return result;
    }

    /** 服务类型排行 */
    public Map<String, Object> typeRank() {
        return typeRank(null);
    }

    public Map<String, Object> typeRank(String community) {
        Map<String, Object> satisfiedMap = new LinkedHashMap<>();
        for (Map<String, Object> row : orderMapper.selectTypeSatisfied(community)) {
            satisfiedMap.put(String.valueOf(row.get("name")), row.get("satisfied"));
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> row : orderMapper.selectTypeRank(community)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("color", row.get("color"));
            item.put("value", i(row.get("value")));
            item.put("satisfied", r1(satisfiedMap.getOrDefault(String.valueOf(row.get("name")), 0)));
            item.put("avgWait", r1(row.get("avgWait")));
            list.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", list);
        return result;
    }

    /** 星期 × 时段热力图 */
    public Map<String, Object> heatmap() {
        return heatmap(null);
    }

    public Map<String, Object> heatmap(String community) {
        // [weekday][hourSlot] 累计
        int[][] grid = new int[7][HOUR_SLOTS.length];
        for (Map<String, Object> row : orderMapper.selectHeatmapRaw(community)) {
            int wd = i(row.get("wd"));           // Monday = 0
            int hour = i(row.get("hr"));
            int slot = Math.max(0, Math.min(HOUR_SLOTS.length - 1, Math.round((hour - 6) / 2f)));
            if (wd >= 0 && wd < 7) {
                grid[wd][slot] += i(row.get("v"));
            }
        }

        List<List<Integer>> data = new ArrayList<>();
        for (int y = 0; y < WEEKDAYS.length; y++) {
            for (int x = 0; x < HOUR_SLOTS.length; x++) {
                List<Integer> point = new ArrayList<>(3);
                point.add(x);
                point.add(y);
                point.add(grid[y][x]);
                data.add(point);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hours", List.of(HOUR_SLOTS));
        result.put("weekdays", List.of(WEEKDAYS));
        result.put("data", data);
        return result;
    }

    /** 社区供需缺口 */
    public Map<String, Object> supplyGap() {
        return supplyGap(null);
    }

    public Map<String, Object> supplyGap(String community) {
        List<Map<String, Object>> communities = new ArrayList<>();
        for (Map<String, Object> row : orderMapper.selectSupplyGap(community)) {
            int demand = i(row.get("demand"));
            int capacity = i(row.get("capacity"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("demand", demand);
            item.put("capacity", capacity);
            item.put("gap", demand - capacity);
            item.put("rate", pct(capacity, demand));
            communities.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("communities", communities);
        return result;
    }

    /** 满意度画像 */
    public Map<String, Object> satisfaction() {
        return satisfaction(null);
    }

    public Map<String, Object> satisfaction(String community) {
        Map<String, Object> dimAvg = reviewMapper.selectDimensionAvg(community);
        List<String> dims = List.of("服务及时性", "服务专业度", "服务态度", "服务内容匹配", "隐私保护", "家属沟通");
        List<Object> scores = new ArrayList<>();
        for (String field : List.of("timely", "profession", "attitude", "matchScore", "privacy", "family")) {
            scores.add(r1(dimAvg.get(field)));
        }
        double overall = Nums.r1(scores.stream().mapToDouble(v -> d(v)).average().orElse(0));

        Map<Integer, Integer> ratingCount = new LinkedHashMap<>();
        for (Map<String, Object> row : reviewMapper.selectRatingDistribution(community)) {
            ratingCount.put(i(row.get("rating")), i(row.get("value")));
        }
        String[] labels = {"非常满意", "满意", "一般", "不满意", "非常不满意"};
        List<Map<String, Object>> distribution = new ArrayList<>();
        for (int idx = 0; idx < labels.length; idx++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", labels[idx]);
            item.put("value", ratingCount.getOrDefault(5 - idx, 0));
            distribution.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dims", dims);
        result.put("scores", scores);
        result.put("overall", overall);
        result.put("distribution", distribution);
        result.put("comments", reviewMapper.selectComments(6, community));
        return result;
    }

    /** 工单明细 */
    public Map<String, Object> orderList(int size) {
        return orderList(size, null);
    }

    public Map<String, Object> orderList(int size, String community) {
        return orderList(size, community, null);
    }

    public Map<String, Object> orderList(int size, String community, String staffId) {
        int limit = size <= 0 ? 50 : Math.min(size, 500);
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> list = orderMapper.selectOrderList(limit, community, staffId);
        result.put("total", i(orderMapper.selectOrderCount(community, staffId)));
        result.put("list", list);
        return result;
    }
}
