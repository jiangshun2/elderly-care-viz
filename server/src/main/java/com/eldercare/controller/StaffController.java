package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import com.eldercare.service.FieldPolicyService;
import jakarta.servlet.http.HttpServletRequest;

@Tag(name = "05 人员分布与响应")
@RestController
@RequestMapping("/api/v1/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;
    private final FieldPolicyService fieldPolicyService;

    @Operation(summary = "人员总览")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview(@RequestParam(required = false) String community) {
        return R.ok(staffService.overview(community));
    }

    @Operation(summary = "社区人员配置")
    @GetMapping("/distribution")
    public R<Map<String, Object>> distribution(@RequestParam(required = false) String community) {
        return R.ok(staffService.distribution(community));
    }

    @Operation(summary = "响应时长箱线图")
    @GetMapping("/response-time")
    public R<Map<String, Object>> responseTime(@RequestParam(required = false) String community) {
        return R.ok(staffService.responseTime(community));
    }

    @Operation(summary = "负荷-满意度散点")
    @GetMapping("/load-satisfaction")
    public R<Map<String, Object>> loadSatisfaction(@RequestParam(required = false) String community) {
        return R.ok(staffService.loadSatisfaction(community));
    }

    @Operation(summary = "岗位技能雷达")
    @GetMapping("/skill-radar")
    public R<Map<String, Object>> skillRadar(@RequestParam(required = false) String community) {
        return R.ok(staffService.skillRadar(community));
    }

    @Operation(summary = "人员档案列表")
    @GetMapping("/staff-list")
    public R<Map<String, Object>> staffList(
            @Parameter(description = "返回条数，默认 50")
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String community, HttpServletRequest request) {
        Map<String, Object> result = staffService.staffList(size, community);
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        String role = principal == null ? "personal" : principal.roleKey();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("list");
        if (rows != null) {
            result.put("list", fieldPolicyService.filterRows(role, "staff", rows));
        }
        return R.ok(result);
    }
}
