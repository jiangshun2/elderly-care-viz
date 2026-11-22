package com.eldercare.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/** 角色字段可见策略。 */
@Mapper
public interface FieldPolicyMapper {

    @Select("SELECT role_key AS roleKey, resource, allowed, updated_by AS updatedBy, " +
            "DATE_FORMAT(updated_at,'%Y-%m-%d %H:%i') AS updatedAt FROM sys_field_policy ORDER BY role_key, resource")
    List<Map<String, Object>> selectAll();

    @Select("SELECT allowed FROM sys_field_policy WHERE role_key = #{roleKey} AND resource = #{resource}")
    String selectAllowed(@Param("roleKey") String roleKey, @Param("resource") String resource);

    @Insert("INSERT INTO sys_field_policy (role_key, resource, allowed, updated_by) VALUES (#{roleKey}, #{resource}, #{allowed}, #{updatedBy}) " +
            "ON DUPLICATE KEY UPDATE allowed = VALUES(allowed), updated_by = VALUES(updated_by), updated_at = CURRENT_TIMESTAMP")
    int upsert(@Param("roleKey") String roleKey, @Param("resource") String resource,
                @Param("allowed") String allowed, @Param("updatedBy") String updatedBy);
}
