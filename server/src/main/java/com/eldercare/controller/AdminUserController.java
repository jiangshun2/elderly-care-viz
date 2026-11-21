package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "10 账号管理")
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "账号列表")
    @GetMapping
    public R<Map<String, Object>> list() {
        return R.ok(adminUserService.list());
    }

    @Operation(summary = "启用或停用账号")
    @PostMapping("/{id}/enabled")
    public R<Void> setEnabled(@PathVariable String id, @RequestParam boolean value, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        adminUserService.setEnabled(id, value, principal, request);
        return R.ok(null);
    }

    @Operation(summary = "重置口令（仅返回一次）")
    @PostMapping("/{id}/reset-password")
    public R<Map<String, Object>> resetPassword(@PathVariable String id, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(adminUserService.resetPassword(id, principal, request));
    }
}
