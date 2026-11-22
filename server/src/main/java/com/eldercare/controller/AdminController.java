package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.AdminService;
import com.eldercare.service.FieldPolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "22 社区管理")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final FieldPolicyService fieldPolicyService;

    @Operation(summary = "账号列表（含个人账号已授权模块）")
    @GetMapping("/accounts")
    public R<Map<String, Object>> accounts() {
        return R.ok(adminService.accounts());
    }

    @Operation(summary = "启用或停用账号")
    @PostMapping("/accounts/{id}/enabled")
    public R<Void> setEnabled(@PathVariable String id, @RequestParam boolean value, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        adminService.setEnabled(id, value, principal, request);
        return R.ok(null);
    }

    @Operation(summary = "重置口令（仅返回一次）")
    @PostMapping("/accounts/{id}/reset-password")
    public R<Map<String, Object>> resetPassword(@PathVariable String id, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(adminService.resetPassword(id, principal, request));
    }

    @Operation(summary = "分配个人账号的社区工作台权限")
    @PostMapping("/accounts/{id}/permissions")
    public R<Void> grantPermissions(@PathVariable String id, @RequestBody Map<String, Object> payload,
                                   HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        Object raw = payload.get("modules");
        List<String> modules = raw instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
        adminService.grantModules(id, modules, principal, request);
        return R.ok(null);
    }

    @Operation(summary = "字段级权限策略")
    @GetMapping("/field-policies")
    public R<Map<String, Object>> fieldPolicies() {
        return R.ok(fieldPolicyService.policyView());
    }

    @Operation(summary = "调整字段级权限策略")
    @PostMapping("/field-policies")
    public R<Void> updateFieldPolicy(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        String role = String.valueOf(payload.getOrDefault("role", ""));
        String resource = String.valueOf(payload.getOrDefault("resource", ""));
        Object raw = payload.get("allowed");
        List<String> allowed = raw instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
        fieldPolicyService.update(role, resource, allowed, principal, request);
        return R.ok(null);
    }

    @Operation(summary = "养老机构入驻申请列表")
    @GetMapping("/applications")
    public R<Map<String, Object>> applications(@RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "100") int size) {
        return R.ok(adminService.applications(status, size));
    }

    @Operation(summary = "审核入驻申请（通过后向个人账号发放养老机构账号）")
    @PostMapping("/applications/{id}/review")
    public R<Map<String, Object>> review(@PathVariable String id, @RequestBody Map<String, Object> payload,
                                         HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        String action = String.valueOf(payload.getOrDefault("action", "reject"));
        String note = String.valueOf(payload.getOrDefault("note", ""));
        return R.ok(adminService.reviewApplication(id, action, note, principal, request));
    }
}
