package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.ServiceOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ServiceOrderMapper extends BaseMapper<ServiceOrder> {

    /** 工单总览 */
    @Select("SELECT COUNT(*) AS total, " +
            "SUM(CASE WHEN DATE(create_time) = CURDATE() THEN 1 ELSE 0 END) AS today, " +
            "SUM(CASE WHEN create_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01') THEN 1 ELSE 0 END) AS monthTotal, " +
            "SUM(CASE WHEN status IN ('待审核','待派单','待接单','已接单','服务中','待确认','待回访') THEN 1 ELSE 0 END) AS pending, " +
            "ROUND(AVG(duration), 1) AS avgDuration " +
            "FROM service_order WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectSummary(@Param("community") String community);

    /** 服务类型构成与环比 */
    @Select("SELECT o.service_type AS name, d.color AS color, d.sort AS sort, " +
            "SUM(CASE WHEN o.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) THEN 1 ELSE 0 END) AS value, " +
            "SUM(CASE WHEN o.create_time >= DATE_SUB(CURDATE(), INTERVAL 60 DAY) " +
            "   AND o.create_time < DATE_SUB(CURDATE(), INTERVAL 30 DAY) THEN 1 ELSE 0 END) AS prev " +
            "FROM service_order o LEFT JOIN sys_dict d ON d.dict_type = 'service_type' AND d.name = o.service_type " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR o.community_id = #{community}) " +
            "GROUP BY o.service_type, d.color, d.sort ORDER BY d.sort")
    List<Map<String, Object>> selectTypeSummary(@Param("community") String community);

    /** 需求-供给日趋势 */
    @Select("SELECT DATE_FORMAT(MIN(create_time), '%c/%e') AS day, COUNT(*) AS demand, " +
            "SUM(CASE WHEN status = '已完成' THEN 1 ELSE 0 END) AS supply " +
            "FROM service_order WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community}) " +
            "GROUP BY DATE(create_time) ORDER BY DATE(create_time)")
    List<Map<String, Object>> selectDailyTrend(@Param("days") int days, @Param("community") String community);

    /** 类型排行（近 90 天） */
    @Select("SELECT o.service_type AS name, d.color AS color, COUNT(*) AS value, " +
            "ROUND(AVG(o.wait_minutes), 1) AS avgWait " +
            "FROM service_order o LEFT JOIN sys_dict d ON d.dict_type = 'service_type' AND d.name = o.service_type " +
            "WHERE o.create_time >= DATE_SUB(CURDATE(), INTERVAL 90 DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR o.community_id = #{community}) " +
            "GROUP BY o.service_type, d.color ORDER BY value")
    List<Map<String, Object>> selectTypeRank(@Param("community") String community);

    /** 各类型满意度 */
    @Select("SELECT o.service_type AS name, " +
            "ROUND(SUM(CASE WHEN r.rating >= 4 THEN 1 ELSE 0 END) / COUNT(*) * 100, 1) AS satisfied " +
            "FROM service_review r JOIN service_order o ON o.id = r.order_id " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR o.community_id = #{community}) " +
            "GROUP BY o.service_type")
    List<Map<String, Object>> selectTypeSatisfied(@Param("community") String community);

    /** 星期 × 时段分布（近 30 天） */
    @Select("SELECT WEEKDAY(create_time) AS wd, HOUR(create_time) AS hr, COUNT(*) AS v " +
            "FROM service_order WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community}) " +
            "GROUP BY WEEKDAY(create_time), HOUR(create_time)")
    List<Map<String, Object>> selectHeatmapRaw(@Param("community") String community);

    /** 社区供需缺口（近 30 天需求 vs 人员折算产能） */
    @Select("SELECT c.name AS name, " +
            "(SELECT COUNT(*) FROM service_order o WHERE o.community_id = c.id " +
            "   AND o.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)) AS demand, " +
            "(SELECT COUNT(*) * 62 FROM staff s WHERE s.community_id = c.id) AS capacity " +
            "FROM community c WHERE (#{community} IS NULL OR #{community} = '' OR c.id = #{community}) ORDER BY c.id")
    List<Map<String, Object>> selectSupplyGap(@Param("community") String community);

    /** 工单明细 */
    @Select("SELECT o.id, o.staff_id AS staffId, e.name AS elder, o.service_type AS type, c.name AS community, " +
            "IFNULL(s.name, '待分配') AS staff, o.priority AS priority, o.service_note AS note, " +
            "DATE_FORMAT(o.scheduled_time, '%Y-%m-%d %H:%i') AS scheduledTime, o.status, COALESCE(d.color, CASE WHEN o.status='已完成' THEN '#28a86b' WHEN o.status='已取消' THEN '#98a2b3' WHEN o.status IN ('待审核','待派单','待回访') THEN '#f2a63b' ELSE '#3a6ff0' END) AS statusColor, " +
            "DATE_FORMAT(o.create_time, '%Y-%m-%d %H:%i') AS time, o.duration " +
            "FROM service_order o " +
            "JOIN elder e ON e.id = o.elder_id " +
            "JOIN community c ON c.id = o.community_id " +
            "LEFT JOIN staff s ON s.id = o.staff_id " +
            "LEFT JOIN sys_dict d ON d.dict_type = 'order_status' AND d.name = o.status " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR o.community_id = #{community}) " +
            "AND (#{staffId} IS NULL OR o.staff_id = #{staffId}) " +
            "ORDER BY o.create_time DESC LIMIT #{size}")
    List<Map<String, Object>> selectOrderList(@Param("size") int size, @Param("community") String community, @Param("staffId") String staffId);

    @Select("SELECT COUNT(*) FROM service_order o WHERE " +
            "(#{community} IS NULL OR #{community} = '' OR o.community_id = #{community}) AND (#{staffId} IS NULL OR o.staff_id = #{staffId})")
    Integer selectOrderCount(@Param("community") String community, @Param("staffId") String staffId);

    /** 近 30 天完成工单数（用于人均单量） */
    @Select("SELECT COUNT(*) FROM service_order WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) AND " +
            "(#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Integer selectLast30DaysCount(@Param("community") String community);
}
