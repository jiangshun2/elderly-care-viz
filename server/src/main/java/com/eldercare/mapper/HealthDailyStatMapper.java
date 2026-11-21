package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.HealthDailyStat;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface HealthDailyStatMapper extends BaseMapper<HealthDailyStat> {

    /** 指标异常率日趋势（按指标分组，Service 层再按日期展开） */
    @Select("SELECT DATE_FORMAT(MIN(stat_date), '%c/%e') AS day, indicator_key AS k, " +
            "ROUND(SUM(abnormal_cnt) / SUM(sample_cnt) * 100, 1) AS rate " +
            "FROM health_daily_stat WHERE stat_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community}) " +
            "GROUP BY stat_date, indicator_key ORDER BY stat_date, indicator_key")
    List<Map<String, Object>> selectIndicatorTrend(@Param("days") int days, @Param("community") String community);

    /** 趋势日期轴 */
    @Select("SELECT DISTINCT DATE_FORMAT(stat_date, '%c/%e') AS day, stat_date AS d " +
            "FROM health_daily_stat WHERE stat_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community}) " +
            "ORDER BY stat_date")
    List<Map<String, Object>> selectDays(@Param("days") int days, @Param("community") String community);
}
