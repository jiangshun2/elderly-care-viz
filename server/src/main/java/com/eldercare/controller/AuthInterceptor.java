package com.eldercare.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.R;
import com.eldercare.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    public static final String PRINCIPAL_ATTRIBUTE = AuthPrincipal.class.getName();
    private static final Map<String, Set<String>> ROLE_MODULES = Map.of(
            "platform_admin", Set.of("overview", "health", "service", "emergency", "staff", "elder", "todo", "export", "audit", "admin", "auth"),
            "institution_manager", Set.of("overview", "health", "service", "emergency", "staff", "elder", "todo", "export", "audit", "auth"),
            "community_social_worker", Set.of("overview", "service", "emergency", "elder", "todo", "export", "auth"),
            "health_followup", Set.of("overview", "health", "emergency", "elder", "todo", "export", "auth"),
            "service_dispatcher", Set.of("overview", "service", "staff", "elder", "todo", "export", "auth"),
            "frontline_service", Set.of("service", "todo", "export", "auth"),
            "emergency_duty", Set.of("overview", "emergency", "elder", "todo", "export", "auth"),
            "data_analyst", Set.of("overview", "health", "service", "emergency", "staff", "todo", "export", "auth")
    );

    private final AuthService authService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/v1/")) return true;
        if ("/api/v1/auth/login".equals(uri) && "POST".equalsIgnoreCase(request.getMethod())) return true;

        AuthPrincipal principal = authService.authenticate(bearerToken(request));
        if (principal == null) return reject(response, 401, "登录已过期，请重新登录");

        String module = uri.substring("/api/v1/".length()).split("/", 2)[0];
        Set<String> allowedModules = ROLE_MODULES.get(principal.roleKey());
        if (allowedModules == null || !allowedModules.contains(module)) {
            return reject(response, 403, "当前岗位无权访问此模块");
        }
        if (!isAllowedOperation(principal.roleKey(), uri, request.getMethod())) {
            return reject(response, 403, "当前岗位无权执行此操作或查看相关明细");
        }
        // 升级接口的社区归属在业务层按事件所在社区校验，这里不要求额外的 community 参数
        if (!"auth".equals(module) && !principal.hasOrganizationScope()
                && !uri.startsWith("/api/v1/emergency/escalations")
                && !uri.startsWith("/api/v1/audit")
                && !uri.startsWith("/api/v1/admin")) {
            String communityId = request.getParameter("community");
            if (communityId == null || !principal.communityIds().contains(communityId)) {
                return reject(response, 403, "请选择已授权社区，或联系管理员调整数据范围");
            }
        }
        request.setAttribute(PRINCIPAL_ATTRIBUTE, principal);
        return true;
    }

    private boolean isAllowedOperation(String role, String uri, String method) {
        if (uri.startsWith("/api/v1/emergency/escalations")) {
            if ("POST".equalsIgnoreCase(method) && uri.endsWith("/ack")) {
                return Set.of("institution_manager", "platform_admin").contains(role);
            }
            return Set.of("community_social_worker", "emergency_duty", "institution_manager", "platform_admin").contains(role);
        }
        if (uri.startsWith("/api/v1/emergency/events/")) {
            return Set.of("community_social_worker", "emergency_duty").contains(role)
                    && (("GET".equalsIgnoreCase(method) &&
                    (uri.endsWith("/responders") || uri.endsWith("/history")))
                    || ("POST".equalsIgnoreCase(method) && uri.endsWith("/actions")));
        }
        if (uri.startsWith("/api/v1/health/abnormal-list") || uri.startsWith("/api/v1/elder/detail/")) {
            return OVERSIGHT_ROLES.contains(role) || "health_followup".equals(role);
        }
        if (uri.startsWith("/api/v1/health/abnormal/")) {
            return "health_followup".equals(role)
                    && (("GET".equalsIgnoreCase(method) && uri.endsWith("/history"))
                    || ("POST".equalsIgnoreCase(method) && uri.endsWith("/actions")));
        }
        if (uri.startsWith("/api/v1/emergency/event-list")) {
            return OVERSIGHT_ROLES.contains(role) || Set.of("community_social_worker", "emergency_duty").contains(role);
        }
        if (uri.startsWith("/api/v1/service/order-list")) {
            return Set.of("institution_manager", "community_social_worker", "service_dispatcher", "frontline_service").contains(role);
        }
        if (uri.startsWith("/api/v1/service/order-candidates")) return MANAGER_ORDER_ROLES.contains(role);
        if ("/api/v1/service/orders".equals(uri) && "POST".equalsIgnoreCase(method)) return MANAGER_ORDER_ROLES.contains(role);
        if (uri.startsWith("/api/v1/service/orders/")) {
            if ("GET".equalsIgnoreCase(method) && uri.endsWith("/staff")) return MANAGER_ORDER_ROLES.contains(role);
            return Set.of("institution_manager", "community_social_worker", "service_dispatcher", "frontline_service").contains(role)
                    && (("GET".equalsIgnoreCase(method) && uri.endsWith("/history")) || "POST".equalsIgnoreCase(method) && uri.endsWith("/actions"));
        }
        if (uri.startsWith("/api/v1/staff/staff-list")) {
            return OVERSIGHT_ROLES.contains(role) || "service_dispatcher".equals(role);
        }
        return true;
    }

    private static final Set<String> MANAGER_ORDER_ROLES = Set.of("institution_manager", "community_social_worker", "service_dispatcher");
    /** 机构负责人与平台管理员可查看授权范围内的明细，用于运营监督与审批；写操作仍按岗位收窄。 */
    private static final Set<String> OVERSIGHT_ROLES = Set.of("platform_admin", "institution_manager");

    static String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) return null;
        return header.substring(7).trim();
    }

    private boolean reject(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), R.fail(code, message));
        return false;
    }
}
