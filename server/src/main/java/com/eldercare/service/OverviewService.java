package com.eldercare.service;

import com.eldercare.mapper.CommunityMapper;
import com.eldercare.mapper.ElderMapper;
import com.eldercare.mapper.NoticeMapper;
import com.eldercare.mapper.ServiceOrderMapper;
import com.eldercare.mapper.ServiceReviewMapper;
import com.eldercare.mapper.StaffMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.eldercare.common.Nums.i;
import static com.eldercare.common.Nums.pct;
import static com.eldercare.common.Nums.r1;

/**
 * 数据驾驶舱总览
 */
@Service
@RequiredArgsConstructor
public class OverviewService {

    private final ElderMapper elderMapper;
    private final StaffMapper staffMapper;
    private final ServiceOrderMapper orderMapper;
    private final ServiceReviewMapper reviewMapper;
    private final NoticeMapper noticeMapper;
    private final CommunityMapper communityMapper;
    private final EmergencyService emergencyService;

    /** 顶部 6 张 KPI 卡所需的全部指标 */
    public Map<String, Object> kpi() {
        return kpi(null);
    }

    public Map<String, Object> kpi(String community) {
        Map<String, Object> agg = elderMapper.selectHealthAgg(community);
        int totalElders = i(agg.get("totalElders"));
        Map<String, Object> staffAgg = staffMapper.selectSummary(community);
        int totalStaff = i(staffAgg.get("total"));

        Map<String, Object> orderAgg = orderMapper.selectSummary(community);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalElders", totalElders);
        result.put("totalStaff", totalStaff);
        result.put("monitoredRate", pct(i(agg.get("monitored")), totalElders));
        result.put("abnormalRate", pct(i(agg.get("abnormalPeople")), totalElders));
        result.put("servedToday", i(orderAgg.get("today")));
        result.put("serviceOrders", i(orderAgg.get("total")));
        result.put("emergencyToday", emergencyService.todayCount(community));
        result.put("emergencyPending", i(emergencyService.overview(community).get("pending")));
        result.put("responseAvg", emergencyService.avgResponse(community));
        result.put("responseRate", emergencyService.meetRate(community));
        result.put("satisfaction", avgRating(community));
        result.put("avgServiceRadius", i(communityMapper.selectAvgRadius(community)));
        result.put("highRiskCount", i(elderMapper.selectHighRiskCount(community)));
        return result;
    }

    /** 满意度均分（按评分分布加权） */
    private double avgRating(String community) {
        long sum = 0;
        long count = 0;
        for (Map<String, Object> row : reviewMapper.selectRatingDistribution(community)) {
            int rating = i(row.get("rating"));
            int value = i(row.get("value"));
            sum += (long) rating * value;
            count += value;
        }
        return count == 0 ? 0d : r1(sum * 1.0 / count);
    }

    /** 通知公告（时间转为相对描述） */
    public List<Map<String, Object>> notices() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> row : noticeMapper.selectLatest(8)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.get("id"));
            item.put("level", row.get("level"));
            item.put("title", row.get("title"));
            item.put("time", relative(row.get("createTime")));
            list.add(item);
        }
        return list;
    }

    private String relative(Object time) {
        if (!(time instanceof LocalDateTime dt)) return "";
        long minutes = Duration.between(dt, LocalDateTime.now()).toMinutes();
        if (minutes < 1) return "刚刚";
        if (minutes < 60) return minutes + " 分钟前";
        long hours = minutes / 60;
        if (hours < 24) return hours + " 小时前";
        return hours / 24 + " 天前";
    }
}
