package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.PortalService;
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

import java.util.Map;

@Tag(name = "20 养老服务门户")
@RestController
@RequestMapping("/api/v1/portal")
@RequiredArgsConstructor
public class PortalController {

    private final PortalService portalService;

    @Operation(summary = "找养老院")
    @GetMapping("/institutions")
    public R<Map<String, Object>> institutions(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String city,
                                              @RequestParam(required = false) String type,
                                              @RequestParam(required = false) String category,
                                              @RequestParam(required = false) String tag,
                                              @RequestParam(required = false) Integer minPrice,
                                              @RequestParam(required = false) Integer maxPrice,
                                              @RequestParam(defaultValue = "60") int size) {
        return R.ok(portalService.institutions(keyword, city, type, category, tag, minPrice, maxPrice, size));
    }

    @Operation(summary = "养老机构详情")
    @GetMapping("/institutions/{id}")
    public R<Map<String, Object>> institutionDetail(@PathVariable String id) {
        return R.ok(portalService.institutionDetail(id));
    }

    @Operation(summary = "老年大学课程")
    @GetMapping("/courses")
    public R<Map<String, Object>> courses(@RequestParam(required = false) String category,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(defaultValue = "60") int size) {
        return R.ok(portalService.courses(category, keyword, size));
    }

    @Operation(summary = "课程详情")
    @GetMapping("/courses/{id}")
    public R<Map<String, Object>> courseDetail(@PathVariable String id) {
        return R.ok(portalService.courseDetail(id));
    }

    @Operation(summary = "养老保健品")
    @GetMapping("/products")
    public R<Map<String, Object>> products(@RequestParam(required = false) String category,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "60") int size) {
        return R.ok(portalService.products(category, keyword, size));
    }

    @Operation(summary = "商品详情")
    @GetMapping("/products/{id}")
    public R<Map<String, Object>> productDetail(@PathVariable String id) {
        return R.ok(portalService.productDetail(id));
    }

    @Operation(summary = "门户概览")
    @GetMapping("/summary")
    public R<Map<String, Object>> summary(HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        boolean includePending = principal != null && "community_admin".equals(principal.roleKey());
        return R.ok(portalService.summary(includePending));
    }

    @Operation(summary = "提交机构入驻申请")
    @PostMapping("/institutions")
    public R<Map<String, Object>> apply(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(portalService.applyInstitution(payload, principal));
    }

    @Operation(summary = "提交养老咨询")
    @PostMapping("/consultations")
    public R<Map<String, Object>> consult(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(portalService.submitConsultation(payload, principal));
    }

    @Operation(summary = "购买养老保健品")
    @PostMapping("/purchases")
    public R<Map<String, Object>> purchase(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(portalService.purchase(payload, principal));
    }
}
