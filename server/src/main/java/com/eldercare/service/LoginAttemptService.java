package com.eldercare.service;

import com.eldercare.mapper.LoginAttemptMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 登录失败限速。计数放在库里，多实例部署同样生效；
 * 使用独立事务（REQUIRES_NEW），避免登录失败抛异常时把计数一起回滚。
 */
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    /** 同一窗口内失败达到该次数即锁定 */
    public static final int MAX_ATTEMPTS = 5;
    /** 失败计数窗口（分钟） */
    public static final int WINDOW_MINUTES = 15;
    /** 触发锁定后的持续时间（分钟） */
    public static final int LOCK_MINUTES = 15;

    private final LoginAttemptMapper loginAttemptMapper;

    public boolean isLocked(String scopeKey) {
        LocalDateTime lockedUntil = loginAttemptMapper.selectLockedUntil(scopeKey);
        return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String scopeKey) {
        try {
            loginAttemptMapper.recordFailure(scopeKey, MAX_ATTEMPTS, WINDOW_MINUTES, LOCK_MINUTES);
        } catch (RuntimeException e) {
            // 限速计数写库失败不能把登录流程打断
            log.warn("登录失败计数写入失败: {}", scopeKey);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clear(String scopeKey) {
        try {
            loginAttemptMapper.clear(scopeKey);
        } catch (RuntimeException e) {
            log.warn("登录失败计数清理失败: {}", scopeKey);
        }
    }
}
