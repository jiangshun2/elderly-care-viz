package com.eldercare.controller;

import com.eldercare.common.R;
import com.eldercare.service.OverviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@Tag(name = "01 数据驾驶舱")
@RestController
@RequestMapping("/api/v1/overview")
@RequiredArgsConstructor
public class OverviewController {

    private final OverviewService overviewService;

    @Operation(summary = "顶部 KPI 指标")
    @GetMapping("/kpi")
    public R<Map<String, Object>> kpi(@RequestParam(required = false) String community) {
        return R.ok(overviewService.kpi(community));
    }

    @Operation(summary = "通知公告")
    @GetMapping("/notices")
    public R<List<Map<String, Object>>> notices() {
        return R.ok(overviewService.notices());
    }
}
