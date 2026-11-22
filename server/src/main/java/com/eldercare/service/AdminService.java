package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.entity.SystemUser;
import com.eldercare.mapper.AccountPermissionMapper;
import com.eldercare.mapper.PortalMapper;
import com.eldercare.mapper.SystemUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 社区管理员：账号治理、个人账号权限分配与养老机构入驻审核。 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final SystemUserMapper userMapper;
    private final AccountPermissionMapper permissionMapper;
    private final PortalMapper portalMapper;
    private final AccountService accountService;
    private final AuthService authService;
    private final AuditService auditService;
    private final SecureRandom random = new SecureRandom();

    /** 账号列表：社区管理员、个人账号（含已授权模块）与机构账号 */
    public Map<String, Object> accounts() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SystemUser user : userMapper.selectList(null)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("username", user.getUsername());
            row.put("displayName", user.getDisplayName());
            row.put("role", user.getRoleKey());
            row.put("staffId", user.getStaffId());
            row.put("institutionId", user.getInstitutionId());
            row.put("communityScope", user.getCommunityScope());
            row.put("enabled", Boolean.TRUE.equals(user.getEnabled()));
            row.put("createTime", user.getCreateTime() == null ? null : TIME_FMT.format(user.getCreateTime()));
            row.put("modules", permissionMapper.selectModules(user.getId()));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", rows.size());
        result.put("list", rows);
        result.put("assignable", accountService.accountOptions().get("modules"));
        return result;
    }

    @Transactional
    public void setEnabled(String id, boolean enabled, AuthPrincipal actor, HttpServletRequest request) {
        SystemUser user = userMapper.selectById(id);
        if (user == null) throw new BizException(404, "账号不存在");
        if (user.getId().equals(actor.userId()) && !enabled) {
            throw new BizException("不能停用当前登录账号");
        }
        user.setEnabled(enabled);
        userMapper.updateById(user);
        auditService.record(actor, "ADMIN", "admin", "sys_user", id, null,
                (enabled ? "启用账号：" : "停用账号：") + user.getUsername(), request);
    }

    @Transactional
    public Map<String, Object> resetPassword(String id, AuthPrincipal actor, HttpServletRequest request) {
        SystemUser user = userMapper.selectById(id);
        if (user == null) throw new BizException(404, "账号不存在");
        String plain = randomPassword();
        user.setPasswordHash(authService.encodePassword(plain));
        userMapper.updateById(user);
        auditService.record(actor, "ADMIN", "admin", "sys_user", id, null,
                "重置口令：" + user.getUsername(), request);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("username", user.getUsername());
        result.put("password", plain);
        result.put("note", "口令只显示这一次，请通过安全渠道转交并要求首次登录后修改");
        return result;
    }

    /** 分配个人账号可见的社区工作台模块 */
    @Transactional
    public void grantModules(String id, List<String> modules, AuthPrincipal actor, HttpServletRequest request) {
        SystemUser user = userMapper.selectById(id);
        if (user == null) throw new BizException(404, "账号不存在");
        if (!"personal".equals(user.getRoleKey())) throw new BizException("只有个人账号可以分配社区工作台权限");
        accountService.grantModules(id, modules, actor.userId());
        auditService.record(actor, "ADMIN", "admin", "sys_user", id, null,
                "分配个人账号权限：" + String.join("/", modules == null ? List.of() : modules), request);
    }

    /** 入驻申请列表 */
    public Map<String, Object> applications(String status, int size) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", portalMapper.countPendingApplications());
        result.put("list", portalMapper.selectApplications(status, size <= 0 ? 100 : Math.min(size, 500)));
        return result;
    }

    /**
     * 审核入驻申请：通过后向申请人的个人账号发放养老机构账号（绑定机构），驳回则记录意见。
     */
    @Transactional
    public Map<String, Object> reviewApplication(String id, String action, String note, AuthPrincipal actor,
                                                  HttpServletRequest request) {
        String status = "approved".equalsIgnoreCase(action) ? "approved" : "rejected";
        String applicantId = portalMapper.selectApplicant(id);
        if (applicantId == null) throw new BizException(404, "入驻申请不存在");

        if ("approved".equals(status)) {
            SystemUser applicant = userMapper.selectById(applicantId);
            if (applicant == null) throw new BizException(404, "申请账号不存在");
            applicant.setInstitutionId(id);
            userMapper.updateById(applicant);
            portalMapper.reviewInstitution(id, status, note == null ? "" : note, actor.userId(), applicantId);
            auditService.record(actor, "ADMIN", "portal", "institution", id, null,
                    "审核通过入驻申请，已向个人账号发放养老机构账号：" + applicant.getUsername(), request);
        } else {
            portalMapper.reviewInstitution(id, status, note == null ? "" : note, actor.userId(), null);
            auditService.record(actor, "ADMIN", "portal", "institution", id, null,
                    "驳回入驻申请：" + (note == null ? "" : note), request);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("status", status);
        result.put("message", "approved".equals(status)
                ? "已通过，并向申请人的个人账号发放养老机构账号。"
                : "已驳回，原因已记录。");
        return result;
    }

    private String randomPassword() {
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
