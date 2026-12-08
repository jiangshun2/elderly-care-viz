package com.eldercare.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface ServiceOrderWorkflowMapper {
    @Select("SELECT id, community_id AS communityId, elder_id AS elderId, status, staff_id AS staffId, creator_id AS creatorId, create_time AS createTime, service_start_time AS startTime FROM service_order WHERE id=#{id} AND (#{community} IS NULL OR community_id=#{community}) FOR UPDATE")
    Map<String,Object> lockOrder(@Param("id") String id, @Param("community") String community);

    @Select("SELECT elder_id FROM sys_user WHERE id=#{userId}")
    String selectUserElderId(@Param("userId") String userId);

    @Select("SELECT id FROM family_elder_relation WHERE family_user_id=#{userId} AND elder_id=#{elderId} AND status='已生效' LIMIT 1")
    String activeFamilyBinding(@Param("userId") String userId, @Param("elderId") String elderId);

    @Select("SELECT id, name FROM staff WHERE id=#{staffId} AND community_id=#{communityId} AND on_duty=1 AND status='在岗' LIMIT 1 FOR UPDATE")
    Map<String,Object> lockEligibleStaff(@Param("staffId") String staffId, @Param("communityId") String communityId);

    @Select("SELECT id, name, role_name AS role FROM staff WHERE community_id=#{communityId} AND on_duty=1 AND status='在岗' ORDER BY name")
    List<Map<String,Object>> availableStaff(@Param("communityId") String communityId);

    @Select("SELECT e.id AS id, e.name AS name, e.age AS age, c.name AS community FROM elder e JOIN community c ON c.id=e.community_id WHERE (#{community} IS NULL OR e.community_id=#{community}) AND (#{keyword} IS NULL OR #{keyword}='' OR e.name LIKE CONCAT('%',#{keyword},'%') OR e.id LIKE CONCAT('%',#{keyword},'%')) ORDER BY e.name LIMIT 100")
    List<Map<String,Object>> elderCandidates(@Param("community") String community, @Param("keyword") String keyword);

    @Select("SELECT id, community_id AS communityId FROM elder WHERE id=#{elderId} AND (#{community} IS NULL OR community_id=#{community})")
    Map<String,Object> selectElderScope(@Param("elderId") String elderId, @Param("community") String community);

    @Select("SELECT id FROM sys_dict WHERE dict_type='service_type' AND name=#{serviceType} LIMIT 1")
    String validServiceType(@Param("serviceType") String serviceType);

    @Insert("INSERT IGNORE INTO service_order (id, elder_id, community_id, service_type, status, create_time, service_note, priority, scheduled_time, creator_id, request_key) VALUES (#{id},#{elderId},#{communityId},#{serviceType},'待审核',NOW(),#{note},#{priority},#{scheduledTime},#{creatorId},#{requestKey})")
    int createOrder(@Param("id") String id, @Param("elderId") String elderId, @Param("communityId") String communityId,
                    @Param("serviceType") String serviceType, @Param("note") String note, @Param("priority") String priority,
                    @Param("scheduledTime") String scheduledTime, @Param("creatorId") String creatorId, @Param("requestKey") String requestKey);

    @Select("SELECT id FROM service_order WHERE request_key=#{requestKey} LIMIT 1")
    String selectOrderIdByRequestKey(@Param("requestKey") String requestKey);

    @Update("UPDATE service_order SET status='待派单' WHERE id=#{id} AND status='待审核'")
    int approve(@Param("id") String id);

    @Update("UPDATE service_order SET staff_id=#{staffId}, status='待接单', wait_minutes=ROUND(TIMESTAMPDIFF(SECOND, create_time, NOW())/60,1) WHERE id=#{id} AND status='待派单' AND staff_id IS NULL")
    int dispatch(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE service_order SET staff_id=#{staffId}, status='待接单' WHERE id=#{id} AND status IN ('待接单','已接单','待回访')")
    int reassign(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE service_order SET staff_id=NULL, status='待派单' WHERE id=#{id} AND status='待接单' AND staff_id=#{staffId}")
    int reject(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE service_order SET status='待回访' WHERE id=#{id} AND status IN ('待接单','已接单') AND staff_id=#{staffId}")
    int reportUnreachable(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE service_order SET scheduled_time=#{scheduledTime} WHERE id=#{id} AND status IN ('待派单','待接单','已接单','待回访')")
    int reschedule(@Param("id") String id, @Param("scheduledTime") String scheduledTime);

    @Update("UPDATE service_order SET status='已接单' WHERE id=#{id} AND status='待接单' AND staff_id=#{staffId}")
    int accept(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE service_order SET status='服务中', service_start_time=NOW() WHERE id=#{id} AND status='已接单' AND staff_id=#{staffId} AND service_start_time IS NULL")
    int start(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE service_order SET status='待确认' WHERE id=#{id} AND status='服务中' AND staff_id=#{staffId} AND service_start_time IS NOT NULL")
    int complete(@Param("id") String id, @Param("staffId") String staffId);

    @Update("UPDATE service_order SET status='已完成', finish_time=NOW(), duration=GREATEST(1,TIMESTAMPDIFF(MINUTE,service_start_time,NOW())) WHERE id=#{id} AND status='待确认' AND finish_time IS NULL")
    int confirm(@Param("id") String id);

    @Update("UPDATE service_order SET status='已取消', finish_time=NOW() WHERE id=#{id} AND status IN ('待审核','待派单','待接单','已接单','待回访') AND finish_time IS NULL")
    int cancel(@Param("id") String id);

    @Insert("INSERT INTO service_order_action (order_id, action_key, from_status, to_status, actor_id, actor_name, staff_id, contact_target, contact_channel, contact_outcome, note) VALUES (#{id},#{action},#{from},#{to},#{actorId},#{actorName},#{staffId},#{contactTarget},#{contactChannel},#{contactOutcome},#{note})")
    int insertAction(@Param("id") String id, @Param("action") String action, @Param("from") String from,
                     @Param("to") String to, @Param("actorId") String actorId, @Param("actorName") String actorName,
                     @Param("staffId") String staffId, @Param("contactTarget") String contactTarget,
                     @Param("contactChannel") String contactChannel, @Param("contactOutcome") String contactOutcome,
                     @Param("note") String note);

    @Select("SELECT action_key AS action, from_status AS fromStatus, to_status AS toStatus, actor_name AS actor, staff_id AS staffId, contact_target AS contactTarget, contact_channel AS contactChannel, contact_outcome AS contactOutcome, note, DATE_FORMAT(create_time,'%Y-%m-%d %H:%i:%s') AS time FROM service_order_action WHERE order_id=#{id} ORDER BY id DESC")
    List<Map<String,Object>> history(@Param("id") String id);
}
