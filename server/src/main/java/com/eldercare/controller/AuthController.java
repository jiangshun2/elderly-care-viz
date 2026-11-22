package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.AuditService;
import com.eldercare.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

/**
 * 身份认证。
 *
 * 角色体系（2026-11-22 重构）：
 *   community_admin —— 社区管理员，合并原「平台运维管理员」与「机构负责人」
 *   personal        —— 个人账号，合并原「社区社工 / 一线服务人员 / 应急值班人员」，
 *                      社区工作台的可见模块由社区管理员按账号分配
 *   养老机构账号     —— 个人账号的入驻申请审核通过后获得机构身份（sys_user.institution_id）
 * 原「健康随访人员 / 服务调度员 / 数据分析质控」三个岗位已删除，对应能力改为按模块授权给个人账号。
 */
@Tag(name = "00 身份认证")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final AuditService auditService;

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    @Operation(summary = "账号登录")
    @PostMapping("/login")
    public ResponseEntity<R<Map<String, Object>>> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        try {
            Map<String, Object> data = authService.login(body.getUsername(), body.getPassword(), request.getRemoteAddr());
            @SuppressWarnings("unchecked")
            Map<String, Object> user = (Map<String, Object>) data.get("user");
            AuthPrincipal actor = new AuthPrincipal(
                    String.valueOf(user.get("id")), String.valueOf(user.get("username")),
                    String.valueOf(user.get("displayName")), String.valueOf(user.get("role")),
                    user.get("staffId") == null ? null : String.valueOf(user.get("staffId")),
                    user.get("institutionId") == null ? null : String.valueOf(user.get("institutionId")),
                    java.util.Set.of());
            auditService.record(actor, "LOGIN", "auth", null, null, null,
                    "登录成功（" + user.get("role") + "）", request);
            return ResponseEntity.ok(R.ok(data));
        } catch (IllegalArgumentException e) {
            // 只记录尝试的账号，不记录口令
            auditService.recordAnonymous(body.getUsername(), "LOGIN_FAIL", "auth", "登录失败：" + e.getMessage(), request);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(R.fail(401, e.getMessage()));
        }
    }

    @Operation(summary = "当前账号与授权范围")
    @GetMapping("/current")
    public R<Map<String, Object>> current(HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(authService.currentUser(principal.userId()));
    }

    @Operation(summary = "退出登录并撤销当前会话")
    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        authService.logout(AuthInterceptor.bearerToken(request));
        auditService.record(principal, "LOGOUT", "auth", null, null, null, "退出登录", request);
        return R.ok(null);
    }
}
