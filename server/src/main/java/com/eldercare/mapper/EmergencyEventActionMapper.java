package com.eldercare.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface EmergencyEventActionMapper {

    @Insert("INSERT INTO emergency_event_action " +
            "(event_id, action_key, from_status, to_status, actor_id, actor_name, staff_id, note) " +
            "VALUES (#{eventId}, #{action}, #{fromStatus}, #{toStatus}, #{actorId}, #{actorName}, #{staffId}, #{note})")
    int insertAction(@Param("eventId") String eventId, @Param("action") String action,
                     @Param("fromStatus") String fromStatus, @Param("toStatus") String toStatus,
                     @Param("actorId") String actorId, @Param("actorName") String actorName,
                     @Param("staffId") String staffId, @Param("note") String note);

    @Select("SELECT action_key AS action, from_status AS fromStatus, to_status AS toStatus, " +
            "actor_name AS actor, staff_id AS staffId, note, DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS time " +
            "FROM emergency_event_action WHERE event_id = #{eventId} ORDER BY id")
    List<Map<String, Object>> selectHistory(@Param("eventId") String eventId);
}
