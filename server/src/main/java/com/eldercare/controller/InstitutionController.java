package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.common.R;
import com.eldercare.mapper.PortalMapper;
import com.eldercare.service.PortalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "23 养老机构账号")
@RestController
@RequestMapping("/api/v1/institution")
@RequiredArgsConstructor
public class InstitutionController {

    private final PortalMapper portalMapper;
    private final PortalService portalService;

    @Operation(summary = "我的机构档案")
    @GetMapping("/profile")
    public R<Map<String, Object>> profile(HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        String institutionId = principal.institutionId();
        if (institutionId == null || institutionId.isBlank()) {
            throw new BizException("当前账号还没有关联的养老机构，入驻申请通过后自动发放");
        }
        return R.ok(portalService.institutionProfile(institutionId));
    }

    @Operation(summary = "更新机构档案")
    @PutMapping("/profile")
    public R<Void> update(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        String institutionId = principal.institutionId();
        if (institutionId == null || institutionId.isBlank()) {
            throw new BizException("当前账号还没有关联的养老机构");
        }
        portalService.updateInstitutionProfile(institutionId, payload);
        return R.ok(null);
    }
}
