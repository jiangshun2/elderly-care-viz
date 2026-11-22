package com.eldercare.service;

import com.eldercare.mapper.AccountPermissionMapper;
import com.eldercare.mapper.PortalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 个人账号相关的授权与档案查询。 */
@Service
@RequiredArgsConstructor
public class AccountService {

    /** 社区管理员可以分配给个人账号的社区工作台模块 */
    public static final Set<String> ASSIGNABLE_MODULES = Set.of("overview", "health", "service", "emergency", "staff", "elder");

    private final AccountPermissionMapper permissionMapper;
    private final PortalMapper portalMapper;

    public List<String> grantedModules(String userId) {
        return permissionMapper.selectModules(userId);
    }

    public List<Map<String, Object>> myInstitutions(String userId) {
        return portalMapper.selectInstitutionsByApplicant(userId);
    }

    /** 覆盖式保存个人账号的模块授权 */
    public void grantModules(String userId, List<String> modules, String grantedBy) {
        permissionMapper.revokeAll(userId);
        if (modules == null) return;
        for (String module : modules) {
            if (!ASSIGNABLE_MODULES.contains(module)) continue;
            permissionMapper.grant(userId, module, grantedBy);
        }
    }

    public Map<String, Object> accountOptions() {
        Map<String, Object> options = new LinkedHashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();
        for (String module : ASSIGNABLE_MODULES) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", module);
            item.put("label", switch (module) {
                case "overview" -> "数据驾驶舱";
                case "health" -> "健康指标分析";
                case "service" -> "服务需求分析";
                case "emergency" -> "紧急事件监测";
                case "staff" -> "人员分布与响应";
                case "elder" -> "老人健康档案";
                default -> module;
            });
            list.add(item);
        }
        options.put("modules", list);
        return options;
    }
}
