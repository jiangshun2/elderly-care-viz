package com.eldercare.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/** 待办与超时统计：全部按当前社区范围实时计算，不做缓存。 */
@Mapper
public interface TodoMapper {

    /** 紧急事件：待受理/待派单/处置中的待办量，以及超出受理或到场时限的数量 */
    @Select("SELECT " +
            "COALESCE(SUM(CASE WHEN status IN ('待响应','已受理','已派单','处置中') THEN 1 ELSE 0 END), 0) AS pending, " +
            "COALESCE(SUM(CASE WHEN status = '待响应' THEN 1 ELSE 0 END), 0) AS unaccepted, " +
            "COALESCE(SUM(CASE " +
            "  WHEN status IN ('待响应','已受理','已派单') AND accept_time IS NULL AND " +
            "       TIMESTAMPDIFF(MINUTE, report_time, NOW()) > " +
            "       CASE level_name WHEN '紧急' THEN #{urgentAccept} WHEN '重要' THEN #{importantAccept} ELSE #{generalAccept} END " +
            "  THEN 1 " +
            "  WHEN status IN ('已受理','已派单') AND accept_time IS NOT NULL AND arrive_time IS NULL AND " +
            "       TIMESTAMPDIFF(MINUTE, report_time, NOW()) > " +
            "       CASE level_name WHEN '紧急' THEN #{urgentArrive} WHEN '重要' THEN #{importantArrive} ELSE #{generalArrive} END " +
            "  THEN 1 ELSE 0 END), 0) AS overdue " +
            "FROM emergency_event " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectEmergencyTodo(@Param("community") String community,
                                            @Param("urgentAccept") int urgentAccept,
                                            @Param("importantAccept") int importantAccept,
                                            @Param("generalAccept") int generalAccept,
                                            @Param("urgentArrive") int urgentArrive,
                                            @Param("importantArrive") int importantArrive,
                                            @Param("generalArrive") int generalArrive);

    /** 服务工单：待派单/待接单超时按创建时长判定，其余待办状态只计数 */
    @Select("SELECT " +
            "COALESCE(SUM(CASE WHEN status IN ('待审核','待派单','待接单','已接单','待确认','待回访') THEN 1 ELSE 0 END), 0) AS pending, " +
            "COALESCE(SUM(CASE WHEN status IN ('待审核','待派单') THEN 1 ELSE 0 END), 0) AS waitingDispatch, " +
            "COALESCE(SUM(CASE " +
            "  WHEN status = '待派单' AND TIMESTAMPDIFF(MINUTE, create_time, NOW()) > #{dispatchMinutes} THEN 1 " +
            "  WHEN status = '待接单' AND TIMESTAMPDIFF(MINUTE, create_time, NOW()) > #{acceptMinutes} THEN 1 " +
            "  ELSE 0 END), 0) AS overdue " +
            "FROM service_order " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectOrderTodo(@Param("community") String community,
                                        @Param("dispatchMinutes") int dispatchMinutes,
                                        @Param("acceptMinutes") int acceptMinutes);

    /** 健康随访：未结案即待办，计划随访日期早于宽限日即超期 */
    @Select("SELECT " +
            "COALESCE(SUM(CASE WHEN status NOT IN ('已处理','误报','重复') THEN 1 ELSE 0 END), 0) AS pending, " +
            "COALESCE(SUM(CASE WHEN status NOT IN ('已处理','误报','重复') AND next_followup_date IS NOT NULL " +
            "  AND next_followup_date < DATE_SUB(CURDATE(), INTERVAL #{graceDays} DAY) THEN 1 ELSE 0 END), 0) AS overdue " +
            "FROM health_followup_case " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectFollowupTodo(@Param("community") String community,
                                           @Param("graceDays") int graceDays);
}
