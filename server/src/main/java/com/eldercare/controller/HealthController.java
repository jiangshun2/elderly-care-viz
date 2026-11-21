package com.eldercare.controller;

import com.eldercare.common.R;
import com.eldercare.service.HealthService;
import com.eldercare.service.HealthFollowupService;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.dto.HealthFollowupActionRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

@Tag(name = "02 健康指标分析")
@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
public class HealthController {

    private final HealthService healthService;
    private final HealthFollowupService followupService;

    @Operation(summary = "健康指标总览")
    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam(required = false) String community) {
        return R.ok(healthService.summary(community));
    }

    @Operation(summary = "指标异常率趋势")
    @GetMapping("/indicator-trend")
    public R<Map<String, Object>> indicatorTrend(
            @Parameter(description = "统计天数，默认 30，最大 90")
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(required = false) String community) {
        return R.ok(healthService.indicatorTrend(days, community));
    }

    @Operation(summary = "年龄段画像")
    @GetMapping("/age-profile")
    public R<Map<String, Object>> ageProfile(@RequestParam(required = false) String community) {
        return R.ok(healthService.ageProfile(community));
    }

    @Operation(summary = "慢病构成")
    @GetMapping("/chronic-disease")
    public R<Map<String, Object>> chronicDisease(@RequestParam(required = false) String community) {
        return R.ok(healthService.chronicDisease(community));
    }

    @Operation(summary = "社区健康对比")
    @GetMapping("/community-compare")
    public R<Map<String, Object>> communityCompare(@RequestParam(required = false) String community) {
        return R.ok(healthService.communityCompare(community));
    }

    @Operation(summary = "风险分层")
    @GetMapping("/risk-score")
    public R<Map<String, Object>> riskScore(@RequestParam(required = false) String community) {
        return R.ok(healthService.riskScore(community));
    }

    @Operation(summary = "指标异常明细")
    @GetMapping("/abnormal-list")
    public R<Map<String, Object>> abnormalList(
            @Parameter(description = "返回条数，默认 60")
            @RequestParam(defaultValue = "60") int size,
            @RequestParam(required = false) String community) {
        return R.ok(healthService.abnormalList(size, community));
    }

    @Operation(summary = "健康异常随访操作")
    @PostMapping("/abnormal/{id}/actions")
    public R<Void> followupAction(@PathVariable long id, @RequestParam(required = false) String community,
                                  @org.springframework.web.bind.annotation.RequestBody HealthFollowupActionRequest input,
                                  HttpServletRequest request) {
        followupService.apply(id, community, (AuthPrincipal) request.getAttribute(AuthPrincipal.class.getName()), input);
        return R.ok(null);
    }

    @Operation(summary = "健康异常随访记录")
    @GetMapping("/abnormal/{id}/history")
    public R<java.util.List<Map<String, Object>>> followupHistory(@PathVariable long id,
            @RequestParam(required = false) String community) {
        return R.ok(followupService.history(id, community));
    }
}
