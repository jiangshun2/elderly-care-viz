package com.eldercare.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.CommunityScopeFilter;
import com.eldercare.common.R;
import com.eldercare.service.AccountService;
import com.eldercare.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashSet;
import java.util.Set;

/**
 * 统一鉴权。
 *
 * 角色体系（2026-11-22 重构后只保留两类登录角色）：
 *   community_admin —— 社区管理员：全部社区工作台模块 + 社区管理（入驻审核、账号治理、审计）
 *   personal        —— 个人账号：养老服务门户、个人中心，以及**由社区管理员分配**的社区工作台模块
 *   养老机构账号     —— 个人账号的入驻申请审核通过后绑定机构（sys_user.institution_id），额外获得机构资料维护能力
 *
 * 原「社区社工 / 一线服务人员 / 应急值班人员 / 健康随访人员 / 服务调度员 / 数据分析质控 / 平台运维管理员 / 机构负责人」
 * 八个岗位已按要求收敛合并，旧角色标识不再出现在任何判断里。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String PRINCIPAL_ATTRIBUTE = AuthPrincipal.class.getName();

    /** 无需登录即可访问的接口（养老服务门户的浏览） */
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/portal/institutions",
            "/api/v1/portal/courses",
            "/api/v1/portal/products",
            "/api/v1/portal/summary"
    );

    /** 社区管理员可见的全部模块 */
    private static final Set<String> ADMIN_MODULES = Set.of(
            "overview", "health", "service", "emergency", "staff", "elder",
            "todo", "export", "import", "audit", "admin", "portal", "my", "institution", "auth", "care"
    );

    /** 个人账号的固定模块（门户、个人中心、待办） */
    /** 个人账号固定模块：门户、个人中心、机构资料、待办，以及导出申请（直出仍需社区管理员） */
    /** import 仅用于让个人账号拿到空的导入能力列表；写接口由 ImportService 再校验社区管理员 */
    private static final Set<String> PERSONAL_BASE_MODULES = Set.of("portal", "my", "institution", "todo", "export", "import", "auth", "care");

    private final AuthService authService;
    private final AccountService accountService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/v1/")) return true;
        if ("/api/v1/auth/login".equals(uri) && "POST".equalsIgnoreCase(request.getMethod())) return true;
        // 邮箱注册：发送验证码与提交注册均无需登录
        if ("/api/v1/auth/register".equals(uri) && "POST".equalsIgnoreCase(request.getMethod())) return true;
        if ("/api/v1/auth/register/code".equals(uri) && "POST".equalsIgnoreCase(request.getMethod())) return true;

        // 门户下的 GET 全部可匿名浏览（含机构/课程/商品详情等子路径）
        boolean publicRead = "GET".equalsIgnoreCase(request.getMethod())
                && (PUBLIC_PATHS.contains(uri) || uri.startsWith("/api/v1/portal/"));
        boolean publicConsult = "POST".equalsIgnoreCase(request.getMethod()) && "/api/v1/portal/consultations".equals(uri);
        if (publicRead || publicConsult) return true;

        AuthPrincipal principal = (AuthPrincipal) request.getAttribute(CommunityScopeFilter.PRINCIPAL_ATTRIBUTE);
        if (principal == null) {
            principal = authService.authenticate(bearerToken(request));
            request.setAttribute(CommunityScopeFilter.PRINCIPAL_ATTRIBUTE, principal);
        }
        if (principal == null) return reject(response, 401, "登录已过期，请重新登录");

        String module = uri.substring("/api/v1/".length()).split("/", 2)[0];
        if (!allowedModules(principal).contains(module)) {
            return reject(response, 403, "当前账号没有访问该功能的权限");
        }
        if (!isAllowedOperation(principal, uri, request.getMethod())) {
            return reject(response, 403, "当前账号无权执行此操作或查看相关明细");
        }
        if (!"auth".equals(module) && !"portal".equals(module) && !"my".equals(module)
                && !"institution".equals(module) && !"export".equals(module) && !"import".equals(module)
                && !"care".equals(module)
                && !principal.hasOrganizationScope()) {
            String communityId = request.getParameter("community");
            if (communityId == null || !principal.communityIds().contains(communityId)) {
                return reject(response, 403, "请选择已授权社区，或联系管理员调整数据范围");
            }
        }
        request.setAttribute(PRINCIPAL_ATTRIBUTE, principal);
        return true;
    }

    /** 计算账号实际可访问的模块集合 */
    public Set<String> allowedModules(AuthPrincipal principal) {
        Set<String> modules = new HashSet<>();
        if ("community_admin".equals(principal.roleKey())) {
            modules.addAll(ADMIN_MODULES);
            return modules;
        }
        // 老人和子女没有社区工作台模块，但必须能进照护闭环。数据范围在服务里按档案和绑定裁剪。
        if ("elder".equals(principal.roleKey()) || "family".equals(principal.roleKey())) {
            modules.addAll(PERSONAL_BASE_MODULES);
            return modules;
        }
        // 个人账号（含已获得机构身份的个人账号）
        modules.addAll(PERSONAL_BASE_MODULES);
        modules.addAll(accountService.grantedModules(principal.userId()));
        return modules;
    }

    /**
     * 敏感明细与写操作的额外限制：
     * 个人账号只有在被授予对应模块时，才能查看明细并执行流转动作；
     * 社区管理员始终可执行。
     */
    private boolean isAllowedOperation(AuthPrincipal principal, String uri, String method) {
        if ("community_admin".equals(principal.roleKey())) return true;
        Set<String> modules = allowedModules(principal);

        if (uri.startsWith("/api/v1/emergency/events/")) {
            return modules.contains("emergency")
                    && (("GET".equalsIgnoreCase(method) && (uri.endsWith("/responders") || uri.endsWith("/history")))
                    || ("POST".equalsIgnoreCase(method) && uri.endsWith("/actions")));
        }
        if (uri.startsWith("/api/v1/health/abnormal-list") || uri.startsWith("/api/v1/elder/detail/")) {
            return modules.contains("health");
        }
        if (uri.startsWith("/api/v1/health/abnormal/")) {
            return modules.contains("health")
                    && (("GET".equalsIgnoreCase(method) && uri.endsWith("/history"))
                    || ("POST".equalsIgnoreCase(method) && uri.endsWith("/actions")));
        }
        if (uri.startsWith("/api/v1/emergency/event-list")) {
            return modules.contains("emergency");
        }
        if (uri.startsWith("/api/v1/service/order-list")) {
            return modules.contains("service");
        }
        if (uri.startsWith("/api/v1/service/order-candidates")) return modules.contains("service");
        if ("/api/v1/service/orders".equals(uri) && "POST".equalsIgnoreCase(method)) return modules.contains("service");
        if (uri.startsWith("/api/v1/service/orders/")) {
            if ("GET".equalsIgnoreCase(method) && uri.endsWith("/staff")) return modules.contains("service");
            return modules.contains("service")
                    && (("GET".equalsIgnoreCase(method) && uri.endsWith("/history")) || "POST".equalsIgnoreCase(method) && uri.endsWith("/actions"));
        }
        if (uri.startsWith("/api/v1/staff/staff-list")) {
            return modules.contains("staff");
        }
        if (uri.startsWith("/api/v1/emergency/escalations")) {
            // 待确认升级清单只给社区管理员；升级动作需要事件模块权限，确认动作由管理员完成
            if ("GET".equalsIgnoreCase(method)) return "community_admin".equals(principal.roleKey());
            if (uri.endsWith("/ack")) return "community_admin".equals(principal.roleKey());
            return modules.contains("emergency");
        }
        return true;
    }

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
