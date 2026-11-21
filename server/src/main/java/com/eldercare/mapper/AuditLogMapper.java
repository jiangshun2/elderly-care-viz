package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {

    @Select("<script>SELECT id, username, display_name AS displayName, role_key AS roleKey, action, module, " +
            "target_type AS targetType, target_id AS targetId, community_id AS communityId, detail, ip, " +
            "DATE_FORMAT(create_time, '%Y-%m-%d %H:%i:%s') AS time " +
            "FROM audit_log " +
            "<where>" +
            "<if test='action != null and action != \"\"'> AND action = #{action}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (username LIKE CONCAT('%',#{keyword},'%') " +
            "OR detail LIKE CONCAT('%',#{keyword},'%'))</if>" +
            " AND create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY" +
            ")" +
            "</where> ORDER BY id DESC LIMIT #{size}</script>")
    List<Map<String, Object>> selectPage(@Param("action") String action, @Param("keyword") String keyword,
                                         @Param("days") int days, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM audit_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY)")
    Integer countRecent(@Param("days") int days);
}
