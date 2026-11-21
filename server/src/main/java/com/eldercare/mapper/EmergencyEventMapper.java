package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.EmergencyEvent;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

public interface EmergencyEventMapper extends BaseMapper<EmergencyEvent> {

    @Select("SELECT id, community_id AS communityId, status, accept_time AS acceptTime, dispatch_time AS dispatchTime, " +
            "arrive_time AS arriveTime, finish_time AS finishTime, report_time AS reportTime " +
            "FROM emergency_event WHERE id = #{id} FOR UPDATE")
    Map<String, Object> selectWorkflowEventForUpdate(@Param("id") String id);

    @Select("SELECT id, community_id AS communityId, status, level_name AS levelName, " +
            "report_time AS reportTime, accept_time AS acceptTime, arrive_time AS arriveTime " +
            "FROM emergency_event WHERE id = #{id}")
    Map<String, Object> selectEscalationTarget(@Param("id") String id);

    @Select("SELECT id FROM staff WHERE id = #{staffId} AND community_id = #{communityId} " +
            "AND on_duty = 1 AND status = '在岗' LIMIT 1 FOR UPDATE")
    String lockAvailableResponder(@Param("staffId") String staffId, @Param("communityId") String communityId);

    @Select("SELECT id, name FROM staff WHERE community_id = #{communityId} AND on_duty = 1 " +
            "AND status = '在岗' AND role_name IN ('急救员', '护理员', '社区社工') ORDER BY name")
    List<Map<String, Object>> selectAvailableResponders(@Param("communityId") String communityId);

    @Update("UPDATE emergency_event SET status = '已受理', accept_time = NOW() " +
            "WHERE id = #{id} AND status = '待响应' AND accept_time IS NULL")
    int acceptEvent(@Param("id") String id);

    @Update("UPDATE emergency_event SET status = '已派单', staff_id = #{staffId}, dispatch_time = NOW() " +
            "WHERE id = #{id} AND status = '已受理' AND dispatch_time IS NULL")
    int dispatchEvent(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE emergency_event SET status = '处置中', arrive_time = NOW(), " +
            "response_time = ROUND(TIMESTAMPDIFF(SECOND, report_time, NOW()) / 60, 1) " +
            "WHERE id = #{id} AND status = '已派单' AND arrive_time IS NULL")
    int arriveEvent(@Param("id") String id);

    @Update("UPDATE emergency_event SET status = '已结案', finish_time = NOW(), " +
            "handle_time = ROUND(TIMESTAMPDIFF(SECOND, arrive_time, NOW()) / 60, 1), result = #{note} " +
            "WHERE id = #{id} AND status = '处置中' AND arrive_time IS NOT NULL AND finish_time IS NULL")
    int closeEvent(@Param("id") String id, @Param("note") String note);

    @Update("UPDATE emergency_event SET status = #{toStatus}, result = #{note} " +
            "WHERE id = #{id} AND status = #{fromStatus} AND finish_time IS NULL")
    int divertEvent(@Param("id") String id, @Param("fromStatus") String fromStatus,
                    @Param("toStatus") String toStatus, @Param("note") String note);

    @Select("SELECT e.id, e.type_name AS type, e.level_name AS level, e.community_id AS communityId, " +
            "c.name AS community, el.name AS elder, DATE_FORMAT(e.report_time, '%Y-%m-%d %H:%i') AS time, e.status " +
            "FROM emergency_event e JOIN community c ON c.id = e.community_id " +
            "LEFT JOIN elder el ON el.id = e.elder_id WHERE e.id = #{id} " +
            "AND (#{communityId} IS NULL OR #{communityId} = '' OR e.community_id = #{communityId})")
    Map<String, Object> selectWorkflowEvent(@Param("id") String id, @Param("communityId") String communityId);

    /** 事件总览（近 90 天） */
    @Select("SELECT " +
            "SUM(CASE WHEN DATE(report_time) = CURDATE() THEN 1 ELSE 0 END) AS today, " +
            "SUM(CASE WHEN report_time >= DATE_FORMAT(CURDATE(), '%Y-%m-01') THEN 1 ELSE 0 END) AS monthCnt, " +
            "SUM(CASE WHEN status IN ('待响应', '已受理', '已派单', '处置中') THEN 1 ELSE 0 END) AS pending, " +
            "SUM(CASE WHEN status IN ('已处置', '已结案') THEN 1 ELSE 0 END) AS handled, " +
            "ROUND(AVG(response_time), 1) AS avgResponse, ROUND(AVG(handle_time), 1) AS avgHandle, " +
            "ROUND(SUM(CASE WHEN response_time <= 5 THEN 1 ELSE 0 END) / " +
            "     SUM(CASE WHEN response_time IS NOT NULL THEN 1 ELSE 0 END) * 100, 1) AS meetRate, " +
            "ROUND(SUM(CASE WHEN status IN ('已处置', '已结案') THEN 1 ELSE 0 END) / COUNT(*) * 100, 1) AS successRate " +
            "FROM emergency_event WHERE status NOT IN ('误报', '重复事件') AND report_time >= DATE_SUB(CURDATE(), INTERVAL 90 DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectSummary(@Param("community") String community);

    /** 事件类型构成（近 90 天） */
    @Select("SELECT e.type_name AS name, d.color AS color, d.sort AS sort, COUNT(*) AS value " +
            "FROM emergency_event e LEFT JOIN sys_dict d ON d.dict_type = 'emergency_type' AND d.name = e.type_name " +
            "WHERE e.status NOT IN ('误报', '重复事件') AND e.report_time >= DATE_SUB(CURDATE(), INTERVAL 90 DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR e.community_id = #{community}) " +
            "GROUP BY e.type_name, d.color, d.sort ORDER BY d.sort")
    List<Map<String, Object>> selectTypeDistribution(@Param("community") String community);

    /** 月度类型堆叠 */
    @Select("SELECT e.type_name AS name, DATE_FORMAT(e.report_time, '%Y-%m') AS `month`, COUNT(*) AS cnt " +
            "FROM emergency_event e WHERE e.status NOT IN ('误报', '重复事件') AND e.report_time >= DATE_SUB(CURDATE(), INTERVAL #{months} MONTH) " +
            "AND (#{community} IS NULL OR #{community} = '' OR e.community_id = #{community}) " +
            "GROUP BY e.type_name, DATE_FORMAT(e.report_time, '%Y-%m')")
    List<Map<String, Object>> selectMonthlyType(@Param("months") int months, @Param("community") String community);

    /** 24 小时分布（近 90 天） */
    @Select("SELECT HOUR(report_time) AS hr, COUNT(*) AS cnt FROM emergency_event " +
            "WHERE status NOT IN ('误报', '重复事件') AND report_time >= DATE_SUB(CURDATE(), INTERVAL 90 DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community}) " +
            "GROUP BY HOUR(report_time)")
    List<Map<String, Object>> selectHourDistribution(@Param("community") String community);

    /** 处置漏斗（近 30 天各阶段到达数与环节耗时） */
    @Select("SELECT COUNT(*) AS reported, " +
            "SUM(accept_time IS NOT NULL) AS accepted, SUM(dispatch_time IS NOT NULL) AS dispatched, " +
            "SUM(arrive_time IS NOT NULL) AS arrived, SUM(finish_time IS NOT NULL) AS finished, " +
            "ROUND(AVG(TIMESTAMPDIFF(SECOND, report_time, accept_time) / 60), 1) AS reportToAccept, " +
            "ROUND(AVG(TIMESTAMPDIFF(SECOND, accept_time, dispatch_time) / 60), 1) AS acceptToDispatch, " +
            "ROUND(AVG(TIMESTAMPDIFF(SECOND, dispatch_time, arrive_time) / 60), 1) AS dispatchToArrive, " +
            "ROUND(AVG(TIMESTAMPDIFF(SECOND, arrive_time, finish_time) / 60), 1) AS arriveToFinish " +
            "FROM emergency_event WHERE status NOT IN ('误报', '重复事件') AND report_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectFunnel(@Param("community") String community);

    /** 响应时长趋势 */
    @Select("SELECT DATE_FORMAT(MIN(report_time), '%c/%e') AS day, " +
            "ROUND(AVG(response_time), 1) AS responseTime, ROUND(AVG(handle_time), 1) AS handleTime, " +
            "COUNT(*) AS `count`, " +
            "ROUND(SUM(CASE WHEN response_time <= 5 THEN 1 ELSE 0 END) / " +
            "     SUM(CASE WHEN response_time IS NOT NULL THEN 1 ELSE 0 END) * 100, 1) AS meetRate " +
            "FROM emergency_event WHERE status NOT IN ('误报', '重复事件') AND report_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community}) " +
            "GROUP BY DATE(report_time) ORDER BY DATE(report_time)")
    List<Map<String, Object>> selectResponseTrend(@Param("days") int days, @Param("community") String community);

    /** 事件台账 */
    @Select("SELECT e.id, e.type_name AS type, e.level_name AS level, d.color AS levelColor, " +
            "c.name AS community, el.name AS elder, el.age AS age, e.device AS device, " +
            "e.trigger_type AS `trigger`, IFNULL(st.name, '待分配') AS staff, " +
            "e.response_time AS responseTime, e.status, ds.color AS statusColor, " +
            "DATE_FORMAT(e.report_time, '%Y-%m-%d %H:%i') AS time, e.result, " +
            "e.report_time AS reportAt, e.accept_time AS acceptAt, e.arrive_time AS arriveAt " +
            "FROM emergency_event e JOIN community c ON c.id = e.community_id " +
            "LEFT JOIN elder el ON el.id = e.elder_id " +
            "LEFT JOIN staff st ON st.id = e.staff_id " +
            "LEFT JOIN sys_dict d ON d.dict_type = 'emergency_level' AND d.name = e.level_name " +
            "LEFT JOIN sys_dict ds ON ds.dict_type = 'emergency_status' AND ds.name = e.status " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR e.community_id = #{community}) " +
            "ORDER BY e.report_time DESC LIMIT #{size}")
    List<Map<String, Object>> selectEventList(@Param("size") int size, @Param("community") String community);

    @Select("SELECT COUNT(*) FROM emergency_event e WHERE " +
            "(#{community} IS NULL OR #{community} = '' OR e.community_id = #{community})")
    Integer selectEventCount(@Param("community") String community);

    @Select("SELECT CONCAT(id, ':', status, ':', COALESCE(UNIX_TIMESTAMP(accept_time), 0), ':', " +
            "COALESCE(UNIX_TIMESTAMP(dispatch_time), 0), ':', COALESCE(UNIX_TIMESTAMP(arrive_time), 0), ':', " +
            "COALESCE(UNIX_TIMESTAMP(finish_time), 0)) FROM emergency_event ORDER BY report_time DESC, id DESC LIMIT 1")
    String selectLatestEventMarker();

    /** 各社区响应时长原始值（箱线图由 Service 层计算五分位） */
    @Select("SELECT c.name AS name, e.response_time AS v " +
            "FROM emergency_event e JOIN community c ON c.id = e.community_id " +
            "WHERE e.status NOT IN ('误报', '重复事件') AND e.report_time >= DATE_SUB(CURDATE(), INTERVAL 90 DAY) AND e.response_time IS NOT NULL " +
            "AND (#{community} IS NULL OR #{community} = '' OR e.community_id = #{community})")
    List<Map<String, Object>> selectResponseValues(@Param("community") String community);

    /** 近半年月度平均响应时长 */
    @Select("SELECT DATE_FORMAT(report_time, '%Y-%m') AS `month`, ROUND(AVG(response_time), 1) AS value " +
            "FROM emergency_event WHERE status NOT IN ('误报', '重复事件') AND report_time >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community}) " +
            "GROUP BY DATE_FORMAT(report_time, '%Y-%m') ORDER BY `month`")
    List<Map<String, Object>> selectMonthlyResponse(@Param("community") String community);

    /** 平均响应时长（近 30 天，供 KPI 复用） */
    @Select("SELECT ROUND(AVG(response_time), 1) FROM emergency_event " +
            "WHERE status NOT IN ('误报', '重复事件') AND report_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) AND response_time IS NOT NULL " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Double selectAvgResponse30d(@Param("community") String community);

    /** 事件总数 */
    @Select("SELECT COUNT(*) FROM emergency_event")
    Integer selectTotal();
}
