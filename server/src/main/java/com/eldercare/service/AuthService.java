package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.entity.AuthSession;
import com.eldercare.entity.SystemUser;
import com.eldercare.mapper.AuthSessionMapper;
import com.eldercare.mapper.CommunityMapper;
import com.eldercare.mapper.SystemUserMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int SESSION_HOURS = 8;
    /** 勾选「记住我」时的会话有效期（30 天），普通登录仍为 8 小时 */
    private static final int REMEMBER_SESSION_HOURS = 24 * 30;
    private static final int HASH_MAX_ITERATIONS = 1_000_000;
    private final SystemUserMapper userMapper;
    private final AuthSessionMapper sessionMapper;
    private final CommunityMapper communityMapper;
    private final AccountService accountService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final LoginAttemptService loginAttemptService;
    private static final String DUMMY_HASH = createDummyHash();

    @Transactional
    public Map<String, Object> login(String username, String password, String clientAddress, boolean remember) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("请输入账号和密码");
        }
        String normalizedUsername = username.trim();
        // 邮箱注册账号统一按小写匹配；历史上线开通的账号名不含 @，行为不变
        if (normalizedUsername.indexOf('@') >= 0) normalizedUsername = normalizedUsername.toLowerCase(Locale.ROOT);
        String ip = clientAddress == null || clientAddress.isBlank() ? "unknown" : clientAddress;
        String accountKey = "account:" + normalizedUsername.toLowerCase(Locale.ROOT);
        String addressKey = "address:" + ip;
        long now = System.currentTimeMillis();
        if (isLocked(accountKey) || isLocked(addressKey)) {
            throw new IllegalArgumentException("登录失败次数过多，请稍后再试");
        }

        SystemUser user = userMapper.selectByUsername(normalizedUsername);
        boolean passwordMatches = verifyPassword(password, user == null ? DUMMY_HASH : user.getPasswordHash());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled()) || !passwordMatches) {
            registerFailure(accountKey);
            registerFailure(addressKey);
            throw new IllegalArgumentException("账号或密码错误");
        }
        loginAttemptService.clear(accountKey);
        loginAttemptService.clear(addressKey);
        String token = newToken();
        LocalDateTime expiresAt = LocalDateTime.now()
                .plusHours(remember ? REMEMBER_SESSION_HOURS : SESSION_HOURS);
        AuthSession session = new AuthSession();
        session.setId(sha256(token));
        session.setUserId(user.getId());
        session.setExpiresAt(expiresAt);
        sessionMapper.insert(session);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accessToken", token);
        result.put("expiresAt", expiresAt.toString());
        result.put("user", publicUser(user));
        return result;
    }

    public AuthPrincipal authenticate(String token) {
        if (token == null || token.isBlank()) return null;
        AuthSession session = sessionMapper.selectActive(sha256(token));
        if (session == null) return null;
        SystemUser user = userMapper.selectById(session.getUserId());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) return null;
        return principal(user);
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) sessionMapper.revoke(sha256(token));
    }

    public Map<String, Object> currentUser(String userId) {
        SystemUser user = userMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw new IllegalStateException("账号已停用");
        }
        return publicUser(user);
    }

    public SystemUser findActiveUser(String userId) {
        SystemUser user = userMapper.selectById(userId);
        return user != null && Boolean.TRUE.equals(user.getEnabled()) ? user : null;
    }

    public Map<String, Object> publicUser(SystemUser user) {
        AuthPrincipal principal = principal(user);
        List<Map<String, String>> communities = new ArrayList<>();
        for (Map<String, Object> row : communityMapper.selectBaseList()) {
            String id = String.valueOf(row.get("id"));
            if (principal.hasOrganizationScope() || principal.communityIds().contains(id)) {
                communities.add(Map.of("id", id, "name", String.valueOf(row.get("name"))));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("displayName", user.getDisplayName());
        result.put("role", user.getRoleKey());
        result.put("roleLabel", roleLabel(user));
        result.put("staffId", user.getStaffId());
        result.put("institutionId", user.getInstitutionId());
        result.put("allCommunities", principal.hasOrganizationScope());
        result.put("communities", communities);
        // 个人账号可见的社区工作台模块由社区管理员分配，前端据此渲染菜单
        result.put("elderId", user.getElderId());
        if ("elder".equals(user.getRoleKey()) || "family".equals(user.getRoleKey())) {
            result.put("modules", List.of("portal", "my", "care"));
            result.put("allCommunities", false);
            result.put("communities", List.of());
        } else {
            result.put("modules", "community_admin".equals(user.getRoleKey())
                    ? List.of("overview", "health", "service", "emergency", "staff", "elder", "care")
                    : accountService.grantedModules(user.getId()));
        }
        return result;
    }

    /** 岗位显示名：社区管理员 / 个人账号 / 养老机构账号 */
    public String roleLabel(SystemUser user) {
        if ("community_admin".equals(user.getRoleKey())) return "社区管理员";
        if ("elder".equals(user.getRoleKey())) return "老人账号";
        if ("family".equals(user.getRoleKey())) return "子女账号";
        if (user.getInstitutionId() != null && !user.getInstitutionId().isBlank()) return "养老机构账号";
        if (user.getStaffId() != null && !user.getStaffId().isBlank()) return "工作人员";
        return "个人账号";
    }

    private AuthPrincipal principal(SystemUser user) {
        Set<String> scope = new HashSet<>();
        if (user.getCommunityScope() != null) {
            Arrays.stream(user.getCommunityScope().split(","))
                    .map(String::trim).filter(value -> !value.isEmpty()).forEach(scope::add);
        }
        return new AuthPrincipal(user.getId(), user.getUsername(), user.getDisplayName(), user.getRoleKey(),
                user.getStaffId(), user.getInstitutionId(), scope);
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** 是否处于锁定期：计数存在库里，多实例共享 */
    private boolean isLocked(String scopeKey) {
        return loginAttemptService.isLocked(scopeKey);
    }

    /** 记录一次失败并在达到阈值时锁定（独立事务，不随登录失败回滚） */
    private void registerFailure(String scopeKey) {
        loginAttemptService.recordFailure(scopeKey);
    }

    private static String createDummyHash() {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec("unused-invalid-user-password".toCharArray(), salt, 210_000, 256);
            byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return "pbkdf2-sha256$210000$" + Base64.getEncoder().encodeToString(salt) + "$" + Base64.getEncoder().encodeToString(derived);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static String sha256(String value) {
        try {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("无法创建认证会话", e);
        }
    }

    /** 生成与校验格式一致的口令哈希，供管理员重置口令使用 */
    public String encodePassword(String raw) {
        try {
            byte[] salt = new byte[16];
            secureRandom.nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(raw.toCharArray(), salt, 210_000, 256);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return "pbkdf2-sha256$210000$" + Base64.getEncoder().encodeToString(salt)
                    + "$" + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("口令哈希生成失败", e);
        }
    }

    private static boolean verifyPassword(String password, String encoded) {
        try {
            String[] parts = encoded.split("\\$");
            if (parts.length != 4 || !"pbkdf2-sha256".equals(parts[0])) return false;
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 100_000 || iterations > HASH_MAX_ITERATIONS) return false;
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, expected.length * 8);
            byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception ignored) {
            return false;
        }
    }
}
