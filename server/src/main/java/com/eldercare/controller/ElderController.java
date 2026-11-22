package com.eldercare.controller;

import com.eldercare.common.R;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.service.AuditService;
import com.eldercare.service.ElderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@Tag(name = "06 老人健康档案")
@RestController
@RequestMapping("/api/v1/elder")
@RequiredArgsConstructor
public class ElderController {

    private final ElderService elderService;
    private final AuthInterceptor authInterceptor;
    private final AuditService auditService;

    @Operation(summary = "档案列表")
    @GetMapping("/list")
    public R<Map<String, Object>> list(
            @Parameter(description = "返回条数，默认 60")
            @RequestParam(defaultValue = "60") int size,
            @Parameter(description = "社区名称，可选")
            @RequestParam(required = false) String community,
            @Parameter(description = "姓名关键字，可选")
            @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        Map<String, Object> result = elderService.list(size, community, keyword);
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        boolean canViewHealthValues = principal != null && (authInterceptor.allowedModules(principal).contains("health"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("list");
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                row.remove("address");
                if (!canViewHealthValues) {
                    row.remove("score");
                    row.remove("sbp");
                    row.remove("glu");
                    row.remove("hr");
                    row.remove("spo2");
                }
            }
        }
        return R.ok(result);
    }

    @Operation(summary = "档案详情")
    @GetMapping("/detail/{id}")
    public R<Map<String, Object>> detail(@PathVariable String id, HttpServletRequest request) {
        Map<String, Object> detail = elderService.detail(id);
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        Object community = detail.get("communityId");
        // 健康档案属于敏感明细，按人记录一次查看行为
        auditService.record(principal, "VIEW_DETAIL", "elder", "elder", id,
                community == null ? null : String.valueOf(community), "查看老人健康档案详情", request);
        return R.ok(detail);
    }
}
