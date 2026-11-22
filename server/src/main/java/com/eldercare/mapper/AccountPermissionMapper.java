package com.eldercare.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AccountPermissionMapper {

    @Select("SELECT module FROM sys_account_permission WHERE user_id = #{userId}")
    List<String> selectModules(@Param("userId") String userId);

    @Select("SELECT u.username, u.display_name, u.role_key, u.community_scope, u.enabled, " +
            "GROUP_CONCAT(p.module ORDER BY p.module) AS modules " +
            "FROM sys_user u LEFT JOIN sys_account_permission p ON p.user_id = u.id " +
            "WHERE u.role_key = 'personal' GROUP BY u.id, u.username, u.display_name, u.role_key, u.community_scope, u.enabled " +
            "ORDER BY u.username")
    List<java.util.Map<String, Object>> selectPersonalAccounts();

    @Insert("INSERT INTO sys_account_permission (user_id, module, granted_by) VALUES (#{userId}, #{module}, #{grantedBy}) " +
            "ON DUPLICATE KEY UPDATE granted_by = VALUES(granted_by), granted_at = CURRENT_TIMESTAMP")
    int grant(@Param("userId") String userId, @Param("module") String module, @Param("grantedBy") String grantedBy);

    @Delete("DELETE FROM sys_account_permission WHERE user_id = #{userId} AND module = #{module}")
    int revoke(@Param("userId") String userId, @Param("module") String module);

    @Delete("DELETE FROM sys_account_permission WHERE user_id = #{userId}")
    int revokeAll(@Param("userId") String userId);
}
