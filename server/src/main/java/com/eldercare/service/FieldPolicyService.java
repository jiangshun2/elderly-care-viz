package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.mapper.FieldPolicyMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 字段级权限：按角色定义每个资源下可见的字段，列表与详情返回前统一裁剪。
 * 策略存在 {@code sys_field_policy}，表为空时使用代码内置的默认策略。
 */
@Service
@RequiredArgsConstructor
public class FieldPolicyService {

    /** 各资源的字段清单（key 与接口返回字段一致） */
    public static final Map<String, List<Map<String, String>>> FIELDS = Map.of(
            "elder", List.of(
                    field("id", "老人编号"), field("name", "姓名"), field("gender", "性别"), field("age", "年龄"),
                    field("community", "社区"), field("address", "居住地址"), field("living", "居住方式"),
                    field("tags", "慢病标签"), field("score", "健康评分"), field("sbp", "收缩压"),
                    field("glu", "空腹血糖"), field("hr", "心率"), field("spo2", "血氧"),
                    field("device", "设备绑定"), field("lastCheck", "最近随访")),
            "order", List.of(
                    field("id", "工单号"), field("elder", "服务对象"), field("type", "服务类型"),
                    field("priority", "优先级"), field("community", "社区"), field("staff", "服务人员"),
                    field("scheduledTime", "预约时间"), field("note", "需求说明"), field("status", "状态"),
                    field("duration", "时长(分)"), field("time", "服务时间")),
            "event", List.of(
                    field("id", "事件编号"), field("type", "事件类型"), field("level", "级别"),
                    field("community", "社区"), field("elder", "老人"), field("device", "触发设备"),
                    field("trigger", "触发方式"), field("staff", "处置人员"), field("responseTime", "响应(分)"),
                    field("status", "状态"), field("time", "发生时间"), field("result", "处置结果")),
            "staff", List.of(
                    field("id", "工号"), field("name", "姓名"), field("role", "岗位"), field("community", "社区"),
                    field("age", "年龄"), field("phone", "联系电话"), field("orders", "累计服务单"),
                    field("response", "平均响应(分)"), field("satisfaction", "满意度"), field("status", "状态"))
    );

    /** 内置默认策略：社区管理员全量；个人账号默认看不到地址、体征值、需求说明、处置结果与联系方式 */
    private static final Map<String, Map<String, List<String>>> DEFAULTS = Map.of(
            "community_admin", Map.of("elder", List.of("*"), "order", List.of("*"), "event", List.of("*"), "staff", List.of("*")),
            "personal", Map.of(
                    "elder", List.of("id", "name", "gender", "age", "community", "living", "tags", "score", "device", "lastCheck"),
                    "order", List.of("id", "elder", "type", "priority", "community", "staff", "status", "duration", "time"),
                    "event", List.of("id", "type", "level", "community", "elder", "status", "time"),
                    "staff", List.of("id", "name", "role", "community", "orders", "response", "satisfaction", "status"))
    );

    private final FieldPolicyMapper policyMapper;
    private final AuditService auditService;

    /** 该角色在该资源下允许出现的字段；* 表示全部 */
    public Set<String> allowedFields(String roleKey, String resource) {
        String stored = null;
        try {
            stored = policyMapper.selectAllowed(roleKey, resource);
        } catch (RuntimeException e) {
            // 策略表异常时退回默认策略，保证功能可用
            stored = null;
        }
        List<String> configured = null;
        if (stored != null && !stored.isBlank()) {
            configured = split(stored);
        } else {
            configured = DEFAULTS.getOrDefault(roleKey, Map.of()).get(resource);
        }
        if (configured == null) configured = List.of("*");
        return new LinkedHashSet<>(configured);
    }

    /** 按策略裁剪单行 */
    public Map<String, Object> filter(String roleKey, String resource, Map<String, Object> row) {
        return filter(roleKey, resource, row, List.of());
    }

    /** 按策略裁剪单行，并追加因模块授权而额外可见的字段 */
    public Map<String, Object> filter(String roleKey, String resource, Map<String, Object> row, List<String> extraFields) {
        Set<String> allowed = allowedFields(roleKey, resource);
        if (!allowed.contains("*")) allowed.addAll(extraFields);
        if (allowed.contains("*")) return row;
        Map<String, Object> out = new LinkedHashMap<>();
        row.forEach((k, v) -> {
            if (allowed.contains(k)) out.put(k, v);
        });
        return out;
    }

    /** 按策略裁剪列表 */
    public List<Map<String, Object>> filterRows(String roleKey, String resource, List<Map<String, Object>> rows) {
        return filterRows(roleKey, resource, rows, List.of());
    }

    /** 按策略裁剪列表，并追加额外可见字段 */
    public List<Map<String, Object>> filterRows(String roleKey, String resource, List<Map<String, Object>> rows, List<String> extraFields) {
        List<Map<String, Object>> out = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) out.add(filter(roleKey, resource, row, extraFields));
        return out;
    }

    /** 策略视图：角色 × 资源的可见字段 */
    public Map<String, Object> policyView() {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String role : List.of("community_admin", "personal")) {
            for (Map.Entry<String, List<Map<String, String>>> entry : FIELDS.entrySet()) {
                String resource = entry.getKey();
                Set<String> allowed = allowedFields(role, resource);
                List<String> keys = new ArrayList<>();
                for (Map<String, String> f : entry.getValue()) {
                    if (allowed.contains("*") || allowed.contains(f.get("key"))) keys.add(f.get("key"));
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("role", role);
                row.put("roleLabel", "community_admin".equals(role) ? "社区管理员" : "个人账号");
                row.put("resource", resource);
                row.put("resourceLabel", resourceLabel(resource));
                row.put("fields", FIELDS.get(resource));
                row.put("allowed", keys);
                row.put("all", allowed.contains("*"));
                rows.add(row);
            }
        }
        result.put("rows", rows);
        result.put("resources", FIELDS.keySet());
        return result;
    }

    @Transactional
    public void update(String roleKey, String resource, List<String> allowed, AuthPrincipal actor, HttpServletRequest request) {
        if (!FIELDS.containsKey(resource)) throw new BizException("未知的资源类型：" + resource);
        if (!Set.of("community_admin", "personal").contains(roleKey)) throw new BizException("未知的角色：" + roleKey);
        List<String> valid = new ArrayList<>();
        for (String key : allowed == null ? List.<String>of() : allowed) {
            if (FIELDS.get(resource).stream().anyMatch(f -> f.get("key").equals(key))) valid.add(key);
        }
        String value = valid.isEmpty() ? "*" : String.join(",", valid);
        policyMapper.upsert(roleKey, resource, value, actor.userId());
        auditService.record(actor, "ADMIN", "admin", "field_policy", roleKey + ":" + resource, null,
                "调整字段策略 " + roleKey + "/" + resource + "：" + value, request);
    }

    public static String resourceLabel(String resource) {
        return switch (resource) {
            case "elder" -> "老人健康档案";
            case "order" -> "服务工单";
            case "event" -> "紧急事件";
            case "staff" -> "服务人员";
            default -> resource;
        };
    }

    private static Map<String, String> field(String key, String label) {
        return Map.of("key", key, "label", label);
    }

    private static List<String> split(String value) {
        List<String> list = new ArrayList<>();
        for (String part : value.split(",")) {
            String v = part.trim();
            if (!v.isEmpty()) list.add(v);
        }
        return list;
    }
}
