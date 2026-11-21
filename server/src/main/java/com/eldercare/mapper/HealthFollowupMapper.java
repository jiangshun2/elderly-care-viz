package com.eldercare.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface HealthFollowupMapper {
    @Select("SELECT id, elder_id AS elderId, community_id AS communityId FROM vital_abnormal WHERE id=#{id} AND (#{community} IS NULL OR community_id=#{community})")
    Map<String, Object> selectAbnormal(@Param("id") long id, @Param("community") String community);

    @Select("SELECT id, elder_id AS elderId, community_id AS communityId FROM vital_abnormal WHERE id=#{id} AND (#{community} IS NULL OR community_id=#{community}) FOR UPDATE")
    Map<String, Object> lockAbnormal(@Param("id") long id, @Param("community") String community);

    @Insert("INSERT IGNORE INTO health_followup_case (abnormal_id, elder_id, community_id, status) VALUES (#{id}, #{elderId}, #{communityId}, '待核实')")
    int createCaseIfMissing(@Param("id") long id, @Param("elderId") Object elderId, @Param("communityId") Object communityId);

    @Select("SELECT status FROM health_followup_case WHERE abnormal_id=#{id} FOR UPDATE")
    String lockCaseStatus(@Param("id") long id);

    @Update("UPDATE health_followup_case SET status=#{toStatus}, owner_user_id=#{actorId}, next_followup_date=#{nextDate}, version=version+1, updated_at=CURRENT_TIMESTAMP WHERE abnormal_id=#{id} AND status=#{fromStatus}")
    int updateStatus(@Param("id") long id, @Param("fromStatus") String from, @Param("toStatus") String to, @Param("actorId") String actorId, @Param("nextDate") String nextDate);

    @Insert("INSERT INTO health_followup_action (abnormal_id, action_key, from_status, to_status, actor_id, actor_name, contact_target, referral_to, next_followup_date, note) VALUES (#{id}, #{action}, #{from}, #{to}, #{actorId}, #{actorName}, #{contactTarget}, #{referralTo}, #{nextDate}, #{note})")
    int insertAction(@Param("id") long id, @Param("action") String action, @Param("from") String from, @Param("to") String to, @Param("actorId") String actorId, @Param("actorName") String actorName, @Param("contactTarget") String contactTarget, @Param("referralTo") String referralTo, @Param("nextDate") String nextDate, @Param("note") String note);

    @Select("SELECT action_key AS action, from_status AS fromStatus, to_status AS toStatus, actor_name AS actor, contact_target AS contactTarget, referral_to AS referralTo, DATE_FORMAT(next_followup_date,'%Y-%m-%d') AS nextFollowupDate, note, DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s') AS time FROM health_followup_action WHERE abnormal_id=#{id} ORDER BY id DESC")
    List<Map<String, Object>> history(@Param("id") long id);
}
