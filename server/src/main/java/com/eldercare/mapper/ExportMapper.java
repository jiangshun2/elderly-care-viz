package com.eldercare.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/** 导出专用查询：字段按隐私规则收敛，不返回住址、联系方式等敏感列。 */
@Mapper
public interface ExportMapper {

    @Select("<script>SELECT e.id, e.name, e.gender, e.age, c.name AS community, e.risk_level AS riskLevel, " +
            "e.score, e.living, e.device_bound AS device, DATE_FORMAT(e.last_check, '%Y-%m-%d') AS lastCheck, " +
            "e.abnormal_flag AS abnormal " +
            "FROM elder e JOIN community c ON c.id = e.community_id " +
            "<where><if test='community != null and community != \"\"'> AND e.community_id = #{community}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND e.name LIKE CONCAT('%',#{keyword},'%')</if></where>" +
            " ORDER BY e.id LIMIT #{size}</script>")
    List<Map<String, Object>> selectElders(@Param("community") String community,
                                           @Param("keyword") String keyword,
                                           @Param("size") int size);

    @Select("<script>SELECT o.id, el.name AS elder, c.name AS community, o.service_type AS serviceType, " +
            "o.priority, o.status, IFNULL(s.name, '未分配') AS staff, " +
            "DATE_FORMAT(o.create_time, '%Y-%m-%d %H:%i') AS createTime, " +
            "DATE_FORMAT(o.finish_time, '%Y-%m-%d %H:%i') AS finishTime, o.duration " +
            "FROM service_order o JOIN community c ON c.id = o.community_id " +
            "LEFT JOIN elder el ON el.id = o.elder_id LEFT JOIN staff s ON s.id = o.staff_id " +
            "WHERE o.create_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "<if test='community != null and community != \"\"'> AND o.community_id = #{community}</if>" +
            " ORDER BY o.create_time DESC LIMIT #{size}</script>")
    List<Map<String, Object>> selectOrders(@Param("community") String community,
                                           @Param("days") int days,
                                           @Param("size") int size);

    @Select("<script>SELECT e.id, e.type_name AS type, e.level_name AS level, e.status, " +
            "c.name AS community, el.name AS elder, IFNULL(s.name, '未分配') AS staff, " +
            "DATE_FORMAT(e.report_time, '%Y-%m-%d %H:%i') AS reportTime, e.response_time AS responseTime, " +
            "e.result " +
            "FROM emergency_event e JOIN community c ON c.id = e.community_id " +
            "LEFT JOIN elder el ON el.id = e.elder_id LEFT JOIN staff s ON s.id = e.staff_id " +
            "WHERE e.report_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "<if test='community != null and community != \"\"'> AND e.community_id = #{community}</if>" +
            " ORDER BY e.report_time DESC LIMIT #{size}</script>")
    List<Map<String, Object>> selectEvents(@Param("community") String community,
                                           @Param("days") int days,
                                           @Param("size") int size);

    /** 导出文件里标注筛选范围用 */
    @Select("SELECT name FROM community WHERE id = #{id}")
    String selectCommunityName(@Param("id") String id);
}
