package com.eldercare.controller;

import com.eldercare.common.R;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.dto.EmergencyActionRequest;
import com.eldercare.service.EmergencyService;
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
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.annotation.PreDestroy;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import com.eldercare.service.FieldPolicyService;

@Tag(name = "04 紧急事件监测")
@RestController
@RequestMapping("/api/v1/emergency")
@RequiredArgsConstructor
public class EmergencyController {

    private final EmergencyService emergencyService;
    private final FieldPolicyService fieldPolicyService;
    private final ScheduledExecutorService streamScheduler = Executors.newScheduledThreadPool(2);

    @PreDestroy
    void stopStreamScheduler() {
        streamScheduler.shutdownNow();
    }

    @Operation(summary = "紧急事件变更流")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        SseEmitter emitter = new SseEmitter(0L);
        AtomicReference<String> marker = new AtomicReference<>(emergencyService.latestEventMarker());
        AtomicInteger ticks = new AtomicInteger();
        AtomicReference<ScheduledFuture<?>> futureRef = new AtomicReference<>();
        Runnable cleanup = () -> {
            ScheduledFuture<?> future = futureRef.get();
            if (future != null) future.cancel(true);
        };
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());

        ScheduledFuture<?> future = streamScheduler.scheduleAtFixedRate(() -> {
            try {
                String latest = emergencyService.latestEventMarker();
                if (latest != null && !Objects.equals(latest, marker.getAndSet(latest))) {
                    emitter.send(SseEmitter.event().name("change").data("refresh"));
                } else if (ticks.incrementAndGet() % 6 == 0) {
                    emitter.send(SseEmitter.event().comment("keep-alive"));
                }
            } catch (IOException disconnected) {
                cleanup.run();
                emitter.complete();
            } catch (RuntimeException temporarilyUnavailable) {
                // Keep the stream alive; a later poll can recover after a temporary database outage.
            }
        }, 10, 10, TimeUnit.SECONDS);
        futureRef.set(future);
        return emitter;
    }

    @Operation(summary = "事件总览")
    @GetMapping("/overview")
    public R<Map<String, Object>> overview(@RequestParam(required = false) String community) {
        return R.ok(emergencyService.overview(community));
    }

    @Operation(summary = "月度事件类型分布")
    @GetMapping("/type-dist")
    public R<Map<String, Object>> typeDist(
            @Parameter(description = "统计月数，默认 6")
            @RequestParam(defaultValue = "6") int months,
            @RequestParam(required = false) String community) {
        return R.ok(emergencyService.typeDist(months, community));
    }

    @Operation(summary = "24 小时高发时段")
    @GetMapping("/hour-dist")
    public R<Map<String, Object>> hourDist(@RequestParam(required = false) String community) {
        return R.ok(emergencyService.hourDist(community));
    }

    @Operation(summary = "处置漏斗")
    @GetMapping("/handle-funnel")
    public R<Map<String, Object>> funnel(@RequestParam(required = false) String community) {
        return R.ok(emergencyService.funnel(community));
    }

    @Operation(summary = "响应时长趋势")
    @GetMapping("/response-trend")
    public R<Map<String, Object>> responseTrend(
            @Parameter(description = "统计天数，默认 30，最大 90")
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(required = false) String community) {
        return R.ok(emergencyService.responseTrend(days, community));
    }

    @Operation(summary = "实时事件台账")
    @GetMapping("/event-list")
    public R<Map<String, Object>> eventList(
            @Parameter(description = "返回条数，默认 40")
            @RequestParam(defaultValue = "40") int size,
            @RequestParam(required = false) String community, HttpServletRequest request) {
        Map<String, Object> result = emergencyService.eventList(size, community);
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        String role = principal == null ? "personal" : principal.roleKey();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("list");
        if (rows != null) {
            result.put("list", fieldPolicyService.filterRows(role, "event", rows));
        }
        return R.ok(result);
    }

    @Operation(summary = "查询本社区在岗应急人员")
    @GetMapping("/events/{id}/responders")
    public R<java.util.List<Map<String, Object>>> responders(@PathVariable String id,
            @RequestParam(required = false) String community) {
        return R.ok(emergencyService.availableResponders(id, community));
    }

    @Operation(summary = "查询事件追加式操作记录")
    @GetMapping("/events/{id}/history")
    public R<java.util.List<Map<String, Object>>> history(@PathVariable String id,
            @RequestParam(required = false) String community) {
        return R.ok(emergencyService.actionHistory(id, community));
    }

    @Operation(summary = "执行紧急事件处置动作")
    @PostMapping("/events/{id}/actions")
    public R<Void> action(@PathVariable String id, @RequestParam(required = false) String community,
            @RequestBody EmergencyActionRequest body, HttpServletRequest request) {
        AuthPrincipal actor = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        emergencyService.applyAction(id, community, actor, body);
        return R.ok(null);
    }
}
