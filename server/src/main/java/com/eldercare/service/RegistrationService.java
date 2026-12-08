package com.eldercare.service;

import com.eldercare.common.BizException;
import com.eldercare.entity.EmailVerification;
import com.eldercare.entity.SystemUser;
import com.eldercare.mapper.CareLoopMapper;
import com.eldercare.mapper.EmailVerificationMapper;
import com.eldercare.mapper.SystemUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 邮箱自助注册：6 位验证码、5 分钟有效、单邮箱 60 秒冷却、每日上限 10 次，
 * 账号写入现有 sys_user，口令哈希复用 AuthService 的 PBKDF2 规则。
 */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");
    private static final int CODE_TTL_MINUTES = 5;
    private static final int RESEND_SECONDS = 60;
    private static final int DAILY_LIMIT = 10;
    private static final int MAX_FAIL_COUNT = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmailVerificationMapper verificationMapper;
    private final SystemUserMapper userMapper;
    private final AuthService authService;
    private final SmtpMailService mailService;
    private final CareLoopMapper careLoopMapper;

    /** 发送注册验证码。先发信成功再落库，发送失败不消耗每日次数。 */
    public Map<String, Object> sendCode(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        if (userMapper.selectByUsername(email) != null) {
            throw new BizException(409, "该邮箱已注册，请直接登录");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        int countToday = 1;
        EmailVerification record = verificationMapper.selectById(email);
        if (record != null) {
            LocalDateTime lastSentAt = record.getLastSentAt();
            if (lastSentAt != null && lastSentAt.plusSeconds(RESEND_SECONDS).isAfter(now)) {
                long waitSeconds = Math.max(1,
                        Duration.between(now, lastSentAt.plusSeconds(RESEND_SECONDS)).toSeconds());
                throw new BizException(429, "验证码发送过于频繁，请 " + waitSeconds + " 秒后再试");
            }
            boolean sameDay = today.equals(record.getSendDate());
            if (sameDay && record.getSendCountToday() != null && record.getSendCountToday() >= DAILY_LIMIT) {
                throw new BizException(429, "该邮箱今日验证码发送次数已达上限（" + DAILY_LIMIT + " 次），请明天再试");
            }
            countToday = sameDay && record.getSendCountToday() != null ? record.getSendCountToday() + 1 : 1;
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        mailService.sendVerificationCode(email, code);

        String salt = newSalt();
        if (record == null) {
            record = new EmailVerification();
            record.setEmail(email);
            record.setSalt(salt);
            record.setCodeHash(hashCode(salt, code));
            record.setExpiresAt(now.plusMinutes(CODE_TTL_MINUTES));
            record.setLastSentAt(now);
            record.setSendDate(today);
            record.setSendCountToday(countToday);
            record.setFailCount(0);
            record.setUsedAt(null);
            verificationMapper.insert(record);
        } else {
            record.setSalt(salt);
            record.setCodeHash(hashCode(salt, code));
            record.setExpiresAt(now.plusMinutes(CODE_TTL_MINUTES));
            record.setLastSentAt(now);
            record.setSendDate(today);
            record.setSendCountToday(countToday);
            record.setFailCount(0);
            record.setUsedAt(null);
            verificationMapper.updateById(record);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "验证码已发送，请查收邮箱");
        result.put("resendAfterSeconds", RESEND_SECONDS);
        result.put("expiresInSeconds", CODE_TTL_MINUTES * 60);
        return result;
    }

    /**
     * 提交注册。noRollbackFor：验证码错误时需要把 fail_count 持久化，不能被事务回滚；
     * 真正的数据写入在验证通过之后，唯一键冲突仍会回滚。
     */
    @Transactional(noRollbackFor = BizException.class)
    public Map<String, Object> register(String rawEmail, String code, String password, String confirmPassword,
                                        String accountType, String elderId) {
        String email = normalizeEmail(rawEmail);
        if (code == null || !code.trim().matches("\\d{6}")) {
            throw new BizException("请输入 6 位邮箱验证码");
        }
        validatePassword(password, confirmPassword);
        if (userMapper.selectByUsername(email) != null) {
            throw new BizException(409, "该邮箱已注册，请直接登录");
        }

        EmailVerification record = verificationMapper.selectById(email);
        if (record == null || record.getLastSentAt() == null) {
            throw new BizException("请先获取邮箱验证码");
        }
        LocalDateTime now = LocalDateTime.now();
        if (record.getUsedAt() != null) {
            throw new BizException("验证码已使用，请重新获取");
        }
        if (record.getExpiresAt() == null || record.getExpiresAt().isBefore(now)) {
            throw new BizException("验证码已过期，请重新获取");
        }
        int failCount = record.getFailCount() == null ? 0 : record.getFailCount();
        if (failCount >= MAX_FAIL_COUNT) {
            throw new BizException("验证码错误次数过多，请重新获取");
        }
        if (!record.getCodeHash().equals(hashCode(record.getSalt(), code.trim()))) {
            record.setFailCount(failCount + 1);
            verificationMapper.updateById(record);
            throw new BizException("验证码不正确");
        }

        SystemUser user = new SystemUser();
        user.setId(UUID.randomUUID().toString());
        user.setUsername(email);
        user.setDisplayName(displayNameOf(email));
        user.setPasswordHash(authService.encodePassword(password));
        String role = normalizeAccountType(accountType);
        user.setRoleKey(role);
        // 自助注册不能拿到全社区。老人看本人档案，子女看审核通过的绑定。
        user.setCommunityScope("");
        if ("elder".equals(role) && elderId != null && !elderId.isBlank()) {
            String archiveId = elderId.trim();
            if (careLoopMapper.selectElderExists(archiveId) == null) throw new BizException("没有找到这个老人编号");
            if (careLoopMapper.selectOtherElderAccount(archiveId, "") != null) throw new BizException("这份档案已经绑定了其他老人账号");
            user.setElderId(archiveId);
        }
        user.setEnabled(true);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "该邮箱已注册，请直接登录");
        }

        record.setUsedAt(now);
        verificationMapper.updateById(record);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("username", email);
        result.put("role", role);
        result.put("message", "elder".equals(role) ? "老人账号注册成功，请登录老人端" : "子女账号注册成功，请登录子女端");
        return result;
    }

    /** 注册页只能产生老人或子女。缺省按子女处理，是因为家属协同是自助注册的主要场景。 */
    private static String normalizeAccountType(String accountType) {
        String value = accountType == null ? "" : accountType.trim().toLowerCase();
        if (value.isEmpty() || "family".equals(value)) return "family";
        if ("elder".equals(value)) return "elder";
        throw new BizException("注册只能选择老人账号或子女账号");
    }

    private static String normalizeEmail(String rawEmail) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 128 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BizException("请输入有效的邮箱地址");
        }
        return email;
    }

    private static void validatePassword(String password, String confirmPassword) {
        if (password == null || password.isEmpty()) throw new BizException("请输入密码");
        if (password.length() < 8) throw new BizException("密码至少需要 8 个字符");
        if (password.length() > 64) throw new BizException("密码不能超过 64 个字符");
        if (!password.equals(confirmPassword)) throw new BizException("两次输入的密码不一致");
    }

    private static String displayNameOf(String email) {
        String prefix = email.substring(0, email.indexOf('@'));
        return prefix.length() > 64 ? prefix.substring(0, 64) : prefix;
    }

    private static String newSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    private static String hashCode(String salt, String code) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((salt + ":" + code).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalStateException("验证码处理失败", e);
        }
    }
}
