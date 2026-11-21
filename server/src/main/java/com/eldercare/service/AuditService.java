package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.entity.AuditLog;
import com.eldercare.mapper.AuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 关键操作审计。写日志失败不能影响业务，因此单独 try/catch 并降级为 warn。
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditLogMapper auditLogMapper;

    public void record(AuthPrincipal actor, String action, String module, String targetType,
                       String targetId, String communityId, String detail, HttpServletRequest request) {
        AuditLog row = base(action, module, targetType, targetId, communityId, detail, request);
        if (actor != null) {
            row.setUserId(actor.userId());
            row.setUsername(actor.username());
            row.setDisplayName(actor.displayName());
            row.setRoleKey(actor.roleKey());
        }
        save(row);
    }

    public void recordAnonymous(String username, String action, String module, String detail, HttpServletRequest request) {
        AuditLog row = base(action, module, null, null, null, detail, request);
        row.setUsername(username);
        save(row);
    }

    public Map<String, Object> list(String action, String keyword, int days, int size) {
        int d = days <= 0 ? 7 : Math.min(days, 365);
        int s = size <= 0 ? 100 : Math.min(size, 500);
        List<Map<String, Object>> rows = auditLogMapper.selectPage(action, keyword, d, s);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", rows.size());
        result.put("days", d);
        result.put("list", rows);
        return result;
    }

    private AuditLog base(String action, String module, String targetType, String targetId,
                          String communityId, String detail, HttpServletRequest request) {
        AuditLog row = new AuditLog();
        row.setAction(action);
        row.setModule(module == null ? "" : module);
        row.setTargetType(targetType);
        row.setTargetId(targetId);
        row.setCommunityId(communityId);
        row.setDetail(detail == null ? "" : (detail.length() > 250 ? detail.substring(0, 250) : detail));
        if (request != null) {
            row.setIp(request.getRemoteAddr());
            String ua = request.getHeader("User-Agent");
            row.setUserAgent(ua == null ? null : (ua.length() > 250 ? ua.substring(0, 250) : ua));
        }
        return row;
    }

    private void save(AuditLog row) {
        try {
            auditLogMapper.insert(row);
        } catch (RuntimeException e) {
            log.warn("审计日志写入失败: {} {}", row.getAction(), e.getMessage());
        }
    }
}
