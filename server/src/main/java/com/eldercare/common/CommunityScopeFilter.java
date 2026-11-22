package com.eldercare.common;

import com.eldercare.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * 社区范围默认化。
 *
 * 数据范围受限的个人账号，如果只被授权了一个社区，那么「不传 community」应当等价于「只看这个社区」，
 * 而不是直接拒绝。这里在进入拦截器之前把默认社区补进请求参数，让接口与前端行为保持一致；
 * 授权多个社区时仍要求显式指定，避免跨社区混查。
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class CommunityScopeFilter extends OncePerRequestFilter {

    /** 供拦截器复用的登录主体 */
    public static final String PRINCIPAL_ATTRIBUTE = "AUTH_PRINCIPAL";

    private final AuthService authService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/v1/") || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        String token = bearerToken(request);
        if (token == null) {
            chain.doFilter(request, response);
            return;
        }
        AuthPrincipal principal = authService.authenticate(token);
        if (principal != null) request.setAttribute(PRINCIPAL_ATTRIBUTE, principal);
        if (principal == null || principal.hasOrganizationScope()) {
            chain.doFilter(request, response);
            return;
        }
        String requested = request.getParameter("community");
        if (requested != null && !requested.isBlank()) {
            chain.doFilter(request, response);
            return;
        }
        if (principal.communityIds().size() != 1) {
            // 授权多个社区时仍需显式选择
            chain.doFilter(request, response);
            return;
        }
        String scoped = principal.communityIds().iterator().next();
        chain.doFilter(new CommunityScopedRequest(request, scoped), response);
    }

    private static String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) return null;
        return header.substring(7).trim();
    }

    /** 在请求参数中补上默认社区 */
    private static class CommunityScopedRequest extends HttpServletRequestWrapper {
        private final String community;

        CommunityScopedRequest(HttpServletRequest request, String community) {
            super(request);
            this.community = community;
        }

        @Override
        public String getParameter(String name) {
            return "community".equals(name) ? community : super.getParameter(name);
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            Map<String, String[]> map = new HashMap<>(super.getParameterMap());
            map.put("community", new String[] { community });
            return Collections.unmodifiableMap(map);
        }

        @Override
        public Enumeration<String> getParameterNames() {
            return Collections.enumeration(getParameterMap().keySet());
        }

        @Override
        public String[] getParameterValues(String name) {
            String[] values = super.getParameterValues(name);
            if ("community".equals(name)) return new String[] { community };
            return values;
        }
    }
}
