package com.eldercare.controller;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.CareLoopService;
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

/**
 * 五端共用的照护接口。权限不靠前端隐藏，服务里再按老人、子女、工作人员和社区管理员裁剪。
 */
@RestController
@RequestMapping("/api/v1/care")
@RequiredArgsConstructor
public class CareLoopController {

    private final CareLoopService careLoopService;

    @GetMapping("/workspace")
    public R<Map<String, Object>> workspace(HttpServletRequest request) {
        return R.ok(careLoopService.workspace(actor(request)));
    }

    @GetMapping("/summary")
    public R<Map<String, Object>> summary(@RequestParam(required = false) String community, HttpServletRequest request) {
        return R.ok(careLoopService.summary(actor(request), community));
    }

    @PostMapping("/link-self")
    public R<Map<String, Object>> linkSelf(@RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.linkSelf(actor(request), body.get("elderId")));
    }

    @PostMapping("/orders")
    public R<Map<String, Object>> createOrder(@RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.createOrder(actor(request), body));
    }

    @PostMapping("/orders/{id}/actions")
    public R<Map<String, Object>> orderAction(@PathVariable String id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.orderAction(actor(request), id, body));
    }

    @PostMapping("/followups/{id}")
    public R<Map<String, Object>> followup(@PathVariable long id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.submitFollowup(actor(request), id, body));
    }

    @PostMapping("/events")
    public R<Map<String, Object>> createEvent(@RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.createEvent(actor(request), body));
    }

    @PostMapping("/events/{id}/actions")
    public R<Map<String, Object>> eventAction(@PathVariable String id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.eventAction(actor(request), id, body));
    }

    @PostMapping("/bindings")
    public R<Map<String, Object>> requestBinding(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return R.ok(careLoopService.requestBinding(actor(request), body));
    }

    @PostMapping("/bindings/{id}/review")
    public R<Map<String, Object>> reviewBinding(@PathVariable String id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.reviewBinding(actor(request), id, body));
    }

    @PostMapping("/bindings/{id}/revoke")
    public R<Map<String, Object>> revoke(@PathVariable String id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        return R.ok(careLoopService.revokeBinding(actor(request), id, body.get("reason")));
    }

    private static AuthPrincipal actor(HttpServletRequest request) {
        return (AuthPrincipal) request.getAttribute(AuthInterceptor.PRINCIPAL_ATTRIBUTE);
    }
}
