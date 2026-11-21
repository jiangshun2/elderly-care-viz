package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.Staff;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface StaffMapper extends BaseMapper<Staff> {

    /** 人员总览聚合 */
    @Select("SELECT COUNT(*) AS total, SUM(on_duty) AS onDuty, " +
            "ROUND(AVG(avg_response), 1) AS avgResponse, ROUND(AVG(satisfaction), 1) AS avgSatisfaction " +
            "FROM staff WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectSummary(@Param("community") String community);

    /** 岗位构成 */
    @Select("SELECT s.role_name AS name, d.color AS color, COUNT(*) AS cnt, d.sort AS sort " +
            "FROM staff s LEFT JOIN sys_dict d ON d.dict_type = 'staff_role' AND d.name = s.role_name " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR s.community_id = #{community}) " +
            "GROUP BY s.role_name, d.color, d.sort ORDER BY d.sort")
    List<Map<String, Object>> selectRoleDistribution(@Param("community") String community);

    /** 岗位负荷：近 30 天实际承接工单量 vs 按人均日承载 8 单折算的产能 */
    @Select("SELECT s.role_name AS name, COUNT(DISTINCT s.id) AS staffCnt, " +
            "SUM(CASE WHEN o.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) THEN 1 ELSE 0 END) AS `load` " +
            "FROM staff s LEFT JOIN service_order o ON o.staff_id = s.id " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR s.community_id = #{community}) " +
            "GROUP BY s.role_name")
    List<Map<String, Object>> selectRoleWorkload(@Param("community") String community);

    /** 社区人员配置 */
    @Select("SELECT c.name AS name, COUNT(DISTINCT s.id) AS staff, ROUND(c.elders / 28) AS need, " +
            "SUM(s.on_duty) AS onDuty, " +
            "(SELECT ROUND(AVG(e.response_time), 1) FROM emergency_event e " +
            "   WHERE e.community_id = c.id AND e.report_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)) AS avgResponse " +
            "FROM community c LEFT JOIN staff s ON s.community_id = c.id " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR c.id = #{community}) " +
            "GROUP BY c.id, c.name, c.elders ORDER BY c.id")
    List<Map<String, Object>> selectDistribution(@Param("community") String community);

    /** 人员档案列表 */
    @Select("SELECT s.id, s.name, s.role_name AS role, d.color AS roleColor, c.name AS community, " +
            "s.age, s.phone, s.total_orders AS orders, s.avg_response AS response, " +
            "s.satisfaction, s.status " +
            "FROM staff s JOIN community c ON c.id = s.community_id " +
            "LEFT JOIN sys_dict d ON d.dict_type = 'staff_role' AND d.name = s.role_name " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR s.community_id = #{community}) " +
            "ORDER BY s.total_orders DESC LIMIT #{size}")
    List<Map<String, Object>> selectStaffList(@Param("size") int size, @Param("community") String community);

    /** 人员-负荷-满意度散点（近 30 天日均单量） */
    @Select("SELECT s.name AS name, c.name AS community, s.role_name AS role, " +
            "ROUND(COUNT(o.id) / 30.0, 1) AS `load`, s.satisfaction AS satisfaction " +
            "FROM staff s JOIN community c ON c.id = s.community_id " +
            "LEFT JOIN service_order o ON o.staff_id = s.id " +
            "   AND o.create_time >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR s.community_id = #{community}) " +
            "GROUP BY s.id, s.name, c.name, s.role_name, s.satisfaction")
    List<Map<String, Object>> selectLoadSatisfaction(@Param("community") String community);

    /** 在岗人数 */
    @Select("SELECT SUM(on_duty) FROM staff WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Integer selectOnDuty(@Param("community") String community);
}
