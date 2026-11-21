package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.NoticeDelivery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface NoticeDeliveryMapper extends BaseMapper<NoticeDelivery> {

    /** 待确认的升级通知（按岗位收件），附带事件上下文用于待办展示 */
    @Select("SELECT d.id, d.biz_id AS bizId, d.channel, d.sent_by_name AS sentByName, " +
            "DATE_FORMAT(d.sent_at, '%m-%d %H:%i') AS sentAt, d.note, " +
            "e.type_name AS type, e.level_name AS level, c.name AS community, el.name AS elder, e.status " +
            "FROM notice_delivery d " +
            "LEFT JOIN emergency_event e ON d.biz_type = 'emergency' AND e.id = d.biz_id " +
            "LEFT JOIN community c ON c.id = d.community_id " +
            "LEFT JOIN elder el ON el.id = e.elder_id " +
            "WHERE d.acknowledged_at IS NULL AND (#{role} IS NULL OR d.target_role = #{role}) " +
            "AND (#{community} IS NULL OR #{community} = '' OR d.community_id = #{community}) " +
            "ORDER BY d.sent_at DESC LIMIT 50")
    List<Map<String, Object>> selectPending(@Param("role") String role, @Param("community") String community);

    @Select("SELECT COUNT(*) FROM notice_delivery WHERE acknowledged_at IS NULL " +
            "AND (#{role} IS NULL OR target_role = #{role}) " +
            "AND (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Integer countPending(@Param("role") String role, @Param("community") String community);

    /** 确认送达：只有未确认的记录能确认，避免重复确认覆盖时间 */
    @Update("UPDATE notice_delivery SET acknowledged_at = NOW(), acknowledged_by = #{by} " +
            "WHERE id = #{id} AND acknowledged_at IS NULL")
    int acknowledge(@Param("id") long id, @Param("by") String by);

    @Select("SELECT acknowledged_at FROM notice_delivery WHERE id = #{id}")
    java.time.LocalDateTime selectAckAt(@Param("id") long id);

    @Select("SELECT target_role FROM notice_delivery WHERE id = #{id}")
    String selectTargetRole(@Param("id") long id);

    @Select("SELECT community_id FROM notice_delivery WHERE id = #{id}")
    String selectCommunity(@Param("id") long id);
}
