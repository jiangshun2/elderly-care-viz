package com.eldercare.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

/** 登录失败限速计数：放在库里，多实例部署时同样生效。 */
@Mapper
public interface LoginAttemptMapper {

    @Select("SELECT locked_until FROM login_attempt WHERE scope_key = #{scopeKey}")
    LocalDateTime selectLockedUntil(@Param("scopeKey") String scopeKey);

    @Select("SELECT attempt_count, window_started FROM login_attempt WHERE scope_key = #{scopeKey}")
    java.util.Map<String, Object> selectWindow(@Param("scopeKey") String scopeKey);

    @Insert("INSERT INTO login_attempt (scope_key, attempt_count, window_started) VALUES (#{scopeKey}, 1, NOW()) " +
            "ON DUPLICATE KEY UPDATE attempt_count = IF(TIMESTAMPDIFF(MINUTE, window_started, NOW()) > #{windowMinutes}, 1, attempt_count + 1), " +
            "window_started = IF(TIMESTAMPDIFF(MINUTE, window_started, NOW()) > #{windowMinutes}, NOW(), window_started), " +
            "locked_until = IF(TIMESTAMPDIFF(MINUTE, window_started, NOW()) > #{windowMinutes}, NULL, " +
            "IF(attempt_count + 1 >= #{maxAttempts}, DATE_ADD(NOW(), INTERVAL #{lockMinutes} MINUTE), locked_until))")
    int recordFailure(@Param("scopeKey") String scopeKey,
                       @Param("maxAttempts") int maxAttempts,
                       @Param("windowMinutes") int windowMinutes,
                       @Param("lockMinutes") int lockMinutes);

    @Delete("DELETE FROM login_attempt WHERE scope_key = #{scopeKey}")
    int clear(@Param("scopeKey") String scopeKey);
}
