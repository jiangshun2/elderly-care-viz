package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "09 审计日志")
@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @Operation(summary = "关键操作审计（近期）")
    @GetMapping("/list")
    public R<Map<String, Object>> list(@RequestParam(required = false) String action,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(defaultValue = "7") int days,
                                       @RequestParam(defaultValue = "100") int size) {
        return R.ok(auditService.list(action, keyword, days, size));
    }
}
