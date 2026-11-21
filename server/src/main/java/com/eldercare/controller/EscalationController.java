package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.dto.EscalationRequest;
import com.eldercare.service.EscalationService;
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

@Tag(name = "08 超时升级")
@RestController
@RequestMapping("/api/v1/emergency/escalations")
@RequiredArgsConstructor
public class EscalationController {

    private final EscalationService escalationService;

    @Operation(summary = "升级事件给机构负责人")
    @PostMapping
    public R<Map<String, Object>> escalate(@RequestBody EscalationRequest body, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(escalationService.escalateEvent(body.getEventId(), body.getChannel(), body.getNote(), principal));
    }

    @Operation(summary = "待确认的升级通知")
    @GetMapping
    public R<Map<String, Object>> pending(@RequestParam(required = false) String community, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        return R.ok(escalationService.pending(community, principal));
    }

    @Operation(summary = "确认送达")
    @PostMapping("/{id}/ack")
    public R<Void> acknowledge(@PathVariable long id, HttpServletRequest request) {
        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
        escalationService.acknowledge(id, principal);
        return R.ok(null);
    }
}
