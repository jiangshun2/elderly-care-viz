package com.eldercare.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 五端闭环只读聚合。写操作仍走原来的工单、随访、事件服务，避免两套状态机。
 */
@Mapper
public interface CareLoopMapper {

    @Select("SELECT elder_id FROM sys_user WHERE id=#{userId}")
    String selectUserElderId(@Param("userId") String userId);

    @Select("SELECT id FROM elder WHERE id=#{elderId}")
    String selectElderExists(@Param("elderId") String elderId);

    @Select("SELECT id FROM sys_user WHERE elder_id=#{elderId} AND id<>#{userId} LIMIT 1")
    String selectOtherElderAccount(@Param("elderId") String elderId, @Param("userId") String userId);

    @Update("UPDATE sys_user SET elder_id=#{elderId} WHERE id=#{userId} AND role_key='elder'")
    int linkElderAccount(@Param("userId") String userId, @Param("elderId") String elderId);

    @Select("SELECT community_id FROM staff WHERE id=#{staffId}")
    String selectStaffCommunity(@Param("staffId") String staffId);

    @Select("SELECT id, name FROM staff WHERE community_id=#{communityId} AND on_duty=1 AND status='在岗' ORDER BY name LIMIT 20")
    List<Map<String, Object>> onDutyStaff(@Param("communityId") String communityId);

    @Select("<script>SELECT e.id, e.name, e.gender, e.age, e.community_id AS communityId, c.name AS community, e.address, "
            + "e.risk_level AS risk, e.sbp, e.dbp, e.glu, e.hr, e.spo2, e.sbp_abn AS sbpAbn, e.dbp_abn AS dbpAbn, "
            + "e.glu_abn AS gluAbn, e.hr_abn AS hrAbn, e.spo2_abn AS spo2Abn, DATE_FORMAT(e.last_check,'%Y-%m-%d') AS lastCheck "
            + "FROM elder e JOIN community c ON c.id=e.community_id WHERE e.id IN "
            + "<foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> eldersByIds(@Param("ids") List<String> ids);

    @Select("<script>SELECT e.id FROM elder e <if test='communityId != null and communityId != \"\"'>WHERE e.community_id=#{communityId}</if> ORDER BY e.risk_score DESC, e.id LIMIT #{limit}</script>")
    List<String> elderIdsInCommunity(@Param("communityId") String communityId, @Param("limit") int limit);

    @Select("SELECT COALESCE((SELECT status FROM health_followup_case WHERE abnormal_id=#{id}), '待核实')")
    String followupStatus(@Param("id") long id);

    @Select("SELECT elder_id FROM family_elder_relation WHERE family_user_id=#{userId} AND status='已生效'")
    List<String> activeElderIds(@Param("userId") String userId);

    @Select("<script>SELECT id, family_user_id AS familyUserId, elder_id AS elderId, relation_type AS relationType, scopes, status, "
            + "reviewer_id AS reviewerId, DATE_FORMAT(reviewed_at,'%m-%d %H:%i') AS reviewedAt, "
            + "DATE_FORMAT(expires_at,'%Y-%m-%d') AS expiresAt, revoke_reason AS revokeReason, "
            + "DATE_FORMAT(created_at,'%m-%d %H:%i') AS appliedAt FROM family_elder_relation WHERE "
            + "<choose><when test='familyUserId != null'>family_user_id=#{familyUserId}</when>"
            + "<otherwise>elder_id IN <foreach item='id' collection='elderIds' open='(' separator=',' close=')'>#{id}</foreach></otherwise></choose> "
            + "ORDER BY created_at DESC</script>")
    List<Map<String, Object>> bindings(@Param("familyUserId") String familyUserId, @Param("elderIds") List<String> elderIds);

    @Select("SELECT id, status, scopes FROM family_elder_relation WHERE family_user_id=#{userId} AND elder_id=#{elderId} AND status IN ('待审核','已生效') LIMIT 1")
    Map<String, Object> openBinding(@Param("userId") String userId, @Param("elderId") String elderId);

    @Insert("INSERT INTO family_elder_relation (id, family_user_id, elder_id, relation_type, scopes, status) "
            + "VALUES (#{id}, #{userId}, #{elderId}, #{relation}, #{scopes}, '待审核')")
    int insertBinding(@Param("id") String id, @Param("userId") String userId, @Param("elderId") String elderId,
                       @Param("relation") String relation, @Param("scopes") String scopes);

    @Select("SELECT id, family_user_id AS familyUserId, elder_id AS elderId, status, scopes FROM family_elder_relation WHERE id=#{id} FOR UPDATE")
    Map<String, Object> lockBinding(@Param("id") String id);

    @Update("UPDATE family_elder_relation SET status=#{status}, reviewer_id=#{reviewerId}, reviewed_at=NOW(), expires_at=#{expires}, "
            + "revoke_reason=#{reason}, scopes=#{scopes} WHERE id=#{id} AND status='待审核'")
    int reviewBinding(@Param("id") String id, @Param("status") String status, @Param("reviewerId") String reviewerId,
                       @Param("expires") String expires, @Param("reason") String reason, @Param("scopes") String scopes);

    @Update("UPDATE family_elder_relation SET status='已取消', revoke_reason=#{reason}, reviewed_at=NOW(), reviewer_id=#{reviewerId} "
            + "WHERE id=#{id} AND status='已生效'")
    int revokeBinding(@Param("id") String id, @Param("reason") String reason, @Param("reviewerId") String reviewerId);

    @Select("<script>SELECT a.id, a.elder_id AS elderId, a.indicator AS metric, a.value, a.level_name AS level, "
            + "a.indicator_key AS indicatorKey, DATE_FORMAT(a.check_time,'%m-%d %H:%i') AS time, "
            + "COALESCE(fc.status,'待核实') AS status, DATE_FORMAT(fc.next_followup_date,'%Y-%m-%d') AS due, "
            + "fc.owner_user_id AS owner FROM vital_abnormal a "
            + "LEFT JOIN health_followup_case fc ON fc.abnormal_id=a.id WHERE a.elder_id IN "
            + "<foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach> "
            + "ORDER BY a.check_time DESC LIMIT 40</script>")
    List<Map<String, Object>> followups(@Param("ids") List<String> ids);

    @Select("SELECT action_key AS action, from_status AS fromStatus, to_status AS toStatus, actor_name AS actor, note, "
            + "DATE_FORMAT(created_at,'%m-%d %H:%i') AS time FROM health_followup_action WHERE abnormal_id=#{id} ORDER BY id")
    List<Map<String, Object>> followupActions(@Param("id") long id);

    @Select("<script>SELECT o.id, o.elder_id AS elderId, o.service_type AS type, o.status, o.priority, o.staff_id AS staffId, "
            + "s.name AS staffName, o.service_note AS note, DATE_FORMAT(o.scheduled_time,'%Y-%m-%d %H:%i') AS expectAt, "
            + "DATE_FORMAT(o.create_time,'%m-%d %H:%i') AS createdAt, u.display_name AS creator "
            + "FROM service_order o LEFT JOIN staff s ON s.id=o.staff_id LEFT JOIN sys_user u ON u.id=o.creator_id "
            + "WHERE o.elder_id IN <foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach> "
            + "ORDER BY o.create_time DESC LIMIT 40</script>")
    List<Map<String, Object>> ordersByElders(@Param("ids") List<String> ids);

    @Select("SELECT action_key AS action, from_status AS fromStatus, to_status AS toStatus, actor_name AS actor, note, "
            + "DATE_FORMAT(create_time,'%m-%d %H:%i') AS time FROM service_order_action WHERE order_id=#{id} ORDER BY id")
    List<Map<String, Object>> orderActions(@Param("id") String id);

    @Select("<script>SELECT id, elder_id AS elderId, type_name AS typeName, level_name AS level, status, "
            + "DATE_FORMAT(report_time,'%m-%d %H:%i') AS time, result FROM emergency_event WHERE elder_id IN "
            + "<foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach> "
            + "ORDER BY report_time DESC LIMIT 30</script>")
    List<Map<String, Object>> events(@Param("ids") List<String> ids);

    @Select("SELECT action_key AS action, from_status AS fromStatus, to_status AS toStatus, actor_name AS actor, note, "
            + "DATE_FORMAT(create_time,'%m-%d %H:%i') AS time FROM emergency_event_action WHERE event_id=#{id} ORDER BY id")
    List<Map<String, Object>> eventActions(@Param("id") String id);

    @Insert("INSERT INTO emergency_event (id, type_name, level_name, community_id, elder_id, trigger_type, report_time, status, result) "
            + "VALUES (#{id}, #{typeName}, #{level}, #{communityId}, #{elderId}, '手动触发', NOW(), '待响应', #{situation})")
    int insertEvent(@Param("id") String id, @Param("typeName") String typeName, @Param("level") String level,
                     @Param("communityId") String communityId, @Param("elderId") String elderId, @Param("situation") String situation);

    @Insert("INSERT INTO emergency_event_action (event_id, action_key, from_status, to_status, actor_id, actor_name, note) "
            + "VALUES (#{id}, 'REPORT', '新建', '待响应', #{actorId}, #{actorName}, #{note})")
    int insertEventReport(@Param("id") String id, @Param("actorId") String actorId, @Param("actorName") String actorName, @Param("note") String note);

    @Select("SELECT community_id AS communityId, name FROM elder WHERE id=#{elderId}")
    Map<String, Object> elderCommunity(@Param("elderId") String elderId);

    @Select("SELECT COUNT(*) FROM elder WHERE #{communityId} IS NULL OR community_id=#{communityId}")
    int countElders(@Param("communityId") String communityId);

    @Select("SELECT COUNT(*) FROM elder WHERE (#{communityId} IS NULL OR community_id=#{communityId}) AND risk_level IN ('高风险','极高风险')")
    int countHighRisk(@Param("communityId") String communityId);

    @Select("SELECT COUNT(*) FROM service_order WHERE (#{communityId} IS NULL OR community_id=#{communityId}) AND status NOT IN ('已完成','已取消')")
    int countOpenOrders(@Param("communityId") String communityId);

    @Select("SELECT COUNT(*) FROM emergency_event WHERE (#{communityId} IS NULL OR community_id=#{communityId}) AND status NOT IN ('已结案','误报','重复事件')")
    int countOpenEvents(@Param("communityId") String communityId);

    @Select("SELECT COUNT(*) FROM health_followup_case WHERE (#{communityId} IS NULL OR community_id=#{communityId}) AND status NOT IN ('已处理','误报','重复')")
    int countOpenFollowups(@Param("communityId") String communityId);

    @Select("SELECT COUNT(*) FROM family_elder_relation r JOIN elder e ON e.id=r.elder_id "
            + "WHERE r.status='待审核' AND (#{communityId} IS NULL OR e.community_id=#{communityId})")
    int countPendingBindings(@Param("communityId") String communityId);

    @Select("SELECT display_name FROM sys_user WHERE id=#{id}")
    String selectDisplayName(@Param("id") String id);
}
