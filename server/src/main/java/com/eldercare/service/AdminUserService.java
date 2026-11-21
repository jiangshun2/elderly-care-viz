package com.eldercare.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.entity.SystemUser;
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

/** 账号管理：只允许启停用与重置口令，不提供删除，避免业务历史失去责任人。 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final SystemUserMapper userMapper;
    private final AuthService authService;
    private final AuditService auditService;
    private final SecureRandom random = new SecureRandom();

    public Map<String, Object> list() {
        QueryWrapper<SystemUser> query = new QueryWrapper<>();
        query.orderByAsc("username");
        List<SystemUser> users = userMapper.selectList(query);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SystemUser user : users) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("username", user.getUsername());
            row.put("displayName", user.getDisplayName());
            row.put("role", user.getRoleKey());
            row.put("staffId", user.getStaffId());
            row.put("communityScope", user.getCommunityScope());
            row.put("enabled", Boolean.TRUE.equals(user.getEnabled()));
            row.put("createTime", user.getCreateTime() == null ? null : TIME_FMT.format(user.getCreateTime()));
            rows.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", rows.size());
        result.put("list", rows);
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
        // 审计只记「谁重置了谁」，不记录生成的口令
        auditService.record(actor, "ADMIN", "admin", "sys_user", id, null,
                "重置口令：" + user.getUsername(), request);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("username", user.getUsername());
        result.put("password", plain);
        result.put("note", "口令只显示这一次，请通过安全渠道转交并要求首次登录后修改");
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
