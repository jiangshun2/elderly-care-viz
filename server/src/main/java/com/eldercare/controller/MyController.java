package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.mapper.PortalMapper;
import com.eldercare.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@Tag(name = "21 个人中心")
@RestController
@RequestMapping("/api/v1/my")
@RequiredArgsConstructor
public class MyController {

    private final PortalMapper portalMapper;
    private final AccountService accountService;

    @Operation(summary = "我的入驻申请")
    @GetMapping("/applications")
    public R<Map<String, Object>> applications(@RequestParam(defaultValue = "50") int size, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", accountService.myInstitutions(principal.userId()));
        result.put("grantedModules", accountService.grantedModules(principal.userId()));
        return R.ok(result);
    }

    @Operation(summary = "我的机构申请（含审核结果）")
    @GetMapping("/institutions")
    public R<Map<String, Object>> myInstitutions(HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", accountService.myInstitutions(principal.userId()));
        return R.ok(result);
    }

    @Operation(summary = "我的订单")
    @GetMapping("/purchases")
    public R<Map<String, Object>> purchases(@RequestParam(defaultValue = "50") int size, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", portalMapper.countPurchases(principal.userId()));
        result.put("list", portalMapper.selectPurchases(principal.userId(), size <= 0 ? 50 : Math.min(size, 200)));
        return R.ok(result);
    }

    @Operation(summary = "我的咨询")
    @GetMapping("/consultations")
    public R<Map<String, Object>> consultations(@RequestParam(defaultValue = "50") int size, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", portalMapper.selectConsultations(principal.userId(), size <= 0 ? 50 : Math.min(size, 200)));
        return R.ok(result);
    }
}
