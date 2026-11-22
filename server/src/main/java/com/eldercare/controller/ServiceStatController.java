package com.eldercare.controller;

import com.eldercare.common.R;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.dto.ServiceOrderActionRequest;
import com.eldercare.dto.ServiceOrderCreateRequest;
import com.eldercare.service.ServiceOrderWorkflowService;
import com.eldercare.service.ServiceStatService;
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
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.servlet.http.HttpServletRequest;

import java.util.*;
import com.eldercare.service.FieldPolicyService;

@Tag(name = "03 服务需求分析")
@RestController
@RequestMapping("/api/v1/service")
@RequiredArgsConstructor
public class ServiceStatController {

    private final ServiceStatService serviceStatService;
    private final FieldPolicyService fieldPolicyService;
    private final ServiceOrderWorkflowService orderWorkflowService;

    @Operation(summary = "搜索可登记服务的老人档案")
    @GetMapping("/order-candidates")
    public R<List<Map<String,Object>>> orderCandidates(@RequestParam(required=false) String community,
            @RequestParam(required=false) String keyword, HttpServletRequest request) {
        AuthPrincipal principal=(AuthPrincipal)request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(orderWorkflowService.elderCandidates(community,keyword,principal));
    }

    @Operation(summary = "登记服务需求并创建待审核工单")
    @PostMapping("/orders")
    public R<Map<String,String>> createOrder(@RequestParam(required=false) String community,
            @RequestBody ServiceOrderCreateRequest body, HttpServletRequest request) {
        AuthPrincipal principal=(AuthPrincipal)request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(Map.of("id",orderWorkflowService.create(community,principal,body)));
    }

    @Operation(summary = "服务总览")
    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam(required = false) String community) {
        return R.ok(serviceStatService.summary(community));
    }

    @Operation(summary = "需求-供给趋势")
    @GetMapping("/demand-trend")
    public R<Map<String, Object>> demandTrend(
            @Parameter(description = "统计天数，默认 30，最大 90")
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(required = false) String community) {
        return R.ok(serviceStatService.demandTrend(days, community));
    }

    @Operation(summary = "服务类型排行")
    @GetMapping("/type-rank")
    public R<Map<String, Object>> typeRank(@RequestParam(required = false) String community) {
        return R.ok(serviceStatService.typeRank(community));
    }

    @Operation(summary = "星期×时段热力图")
    @GetMapping("/heatmap")
    public R<Map<String, Object>> heatmap(@RequestParam(required = false) String community) {
        return R.ok(serviceStatService.heatmap(community));
    }

    @Operation(summary = "社区供需缺口")
    @GetMapping("/supply-gap")
    public R<Map<String, Object>> supplyGap(@RequestParam(required = false) String community) {
        return R.ok(serviceStatService.supplyGap(community));
    }

    @Operation(summary = "满意度画像")
    @GetMapping("/satisfaction")
    public R<Map<String, Object>> satisfaction(@RequestParam(required = false) String community, HttpServletRequest request) {
        Map<String, Object> result = serviceStatService.satisfaction(community);
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        if (principal != null && !Set.of("personal").contains(principal.roleKey())) {
            result.put("comments", List.of());
        }
        return R.ok(result);
    }

    @Operation(summary = "工单明细")
    @GetMapping("/order-list")
    public R<Map<String, Object>> orderList(
            @Parameter(description = "返回条数，默认 50")
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String community, HttpServletRequest request) {
        AuthPrincipal principal=(AuthPrincipal)request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        // 个人账号只能看到本人负责的工单，社区管理员不受限
String staffId = principal != null && "personal".equals(principal.roleKey())
                ? (principal.staffId() == null ? "" : principal.staffId()) : null;
        Map<String, Object> result = serviceStatService.orderList(size, community, staffId);
        String role = principal == null ? "personal" : principal.roleKey();
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> rows = (java.util.List<Map<String, Object>>) result.get("list");
        if (rows != null) {
            result.put("list", fieldPolicyService.filterRows(role, "order", rows));
        }
        return R.ok(result);
    }

    @Operation(summary = "查询本社区在岗服务人员")
    @GetMapping("/orders/{id}/staff")
    public R<List<Map<String,Object>>> orderStaff(@PathVariable String id, @RequestParam(required=false) String community) {
        return R.ok(orderWorkflowService.availableStaff(id, community));
    }

    @Operation(summary = "查询工单追加式操作记录")
    @GetMapping("/orders/{id}/history")
    public R<List<Map<String,Object>>> orderHistory(@PathVariable String id, @RequestParam(required=false) String community, HttpServletRequest request) {
        AuthPrincipal principal=(AuthPrincipal)request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(orderWorkflowService.history(id, community, principal));
    }

    @Operation(summary = "执行服务工单操作")
    @PostMapping("/orders/{id}/actions")
    public R<Void> orderAction(@PathVariable String id, @RequestParam(required=false) String community,
            @RequestBody ServiceOrderActionRequest body, HttpServletRequest request) {
        AuthPrincipal principal=(AuthPrincipal)request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        orderWorkflowService.apply(id, community, principal, body);
        return R.ok(null);
    }
}
