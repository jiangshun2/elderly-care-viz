package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.AuthSession;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface AuthSessionMapper extends BaseMapper<AuthSession> {
    @Select("SELECT * FROM sys_auth_session WHERE id = #{id} AND revoked_at IS NULL AND expires_at > NOW() LIMIT 1")
    AuthSession selectActive(@Param("id") String id);

    @Update("UPDATE sys_auth_session SET revoked_at = NOW() WHERE id = #{id} AND revoked_at IS NULL")
    int revoke(@Param("id") String id);
}
