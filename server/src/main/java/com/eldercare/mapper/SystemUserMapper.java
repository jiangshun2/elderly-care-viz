package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.SystemUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface SystemUserMapper extends BaseMapper<SystemUser> {
    @Select("SELECT * FROM sys_user WHERE username = #{username} LIMIT 1")
    SystemUser selectByUsername(@Param("username") String username);
}
