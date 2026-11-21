package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.mapper.ExportMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 受控导出：只导出白名单字段，按岗位限定可导类型，并在审计表留下「谁在什么时候导了什么范围」。
 */
@Service
@RequiredArgsConstructor
public class ExportService {

    private static final int MAX_ROWS = 5000;
    private static final Set<String> ADMIN_ROLES = Set.of("platform_admin", "institution_manager");

    private final ExportMapper exportMapper;
    private final AuditService auditService;

    public record CsvResult(String filename, String content, int rows) {
    }

    public CsvResult export(String type, String community, String keyword, int days, AuthPrincipal actor,
                            HttpServletRequest request) {
        String t = type == null ? "" : type.trim();
        int window = days <= 0 ? 30 : Math.min(days, 365);
        List<String> header = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();
        String label;
        switch (t) {
            case "elders" -> {
                requireRole(actor, Set.of("platform_admin", "institution_manager", "community_social_worker", "health_followup", "service_dispatcher", "data_analyst"));
                header.addAll(List.of("老人编号", "姓名", "性别", "年龄", "社区", "风险等级", "健康评分", "居住方式", "设备状态", "最近监测", "异常标记"));
                for (Map<String, Object> row : exportMapper.selectElders(community, keyword, MAX_ROWS)) {
                    rows.add(List.of(
                            s(row.get("id")), s(row.get("name")), s(row.get("gender")), s(row.get("age")),
                            s(row.get("community")), s(row.get("riskLevel")), s(row.get("score")), s(row.get("living")),
                            s(row.get("device")), s(row.get("lastCheck")), "1".equals(s(row.get("abnormal"))) ? "是" : "否"));
                }
                label = "老人档案";
            }
            case "orders" -> {
                requireRole(actor, Set.of("platform_admin", "institution_manager", "community_social_worker", "service_dispatcher", "data_analyst"));
                header.addAll(List.of("工单号", "老人", "社区", "服务类型", "优先级", "状态", "服务人员", "创建时间", "完成时间", "时长(分)"));
                for (Map<String, Object> row : exportMapper.selectOrders(community, window, MAX_ROWS)) {
                    rows.add(List.of(
                            s(row.get("id")), s(row.get("elder")), s(row.get("community")), s(row.get("serviceType")),
                            s(row.get("priority")), s(row.get("status")), s(row.get("staff")),
                            s(row.get("createTime")), s(row.get("finishTime")), s(row.get("duration"))));
                }
                label = "服务工单";
            }
            case "events" -> {
                requireRole(actor, Set.of("platform_admin", "institution_manager", "community_social_worker", "emergency_duty", "data_analyst"));
                header.addAll(List.of("事件编号", "类型", "级别", "状态", "社区", "老人", "处置人员", "上报时间", "响应(分)", "处置结果"));
                for (Map<String, Object> row : exportMapper.selectEvents(community, window, MAX_ROWS)) {
                    rows.add(List.of(
                            s(row.get("id")), s(row.get("type")), s(row.get("level")), s(row.get("status")),
                            s(row.get("community")), s(row.get("elder")), s(row.get("staff")),
                            s(row.get("reportTime")), s(row.get("responseTime")), s(row.get("result"))));
                }
                label = "紧急事件";
            }
            default -> throw new BizException("不支持的导出类型");
        }

        String scope = community == null || community.isBlank() ? "全部社区" : community;
        auditService.record(actor, "EXPORT", "export", t, null, community,
                "导出" + label + " " + rows.size() + " 条（" + scope + "，近 " + window + " 天）", request);

        return new CsvResult(label + "-" + java.time.LocalDate.now() + ".csv", buildCsv(header, rows), rows.size());
    }

    private void requireRole(AuthPrincipal actor, Set<String> allowed) {
        if (!allowed.contains(actor.roleKey())) {
            throw new BizException(403, "当前岗位不允许导出该类型数据");
        }
    }

    private String buildCsv(List<String> header, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(String.join(",", header)).append("\r\n");
        for (List<String> row : rows) {
            List<String> escaped = new ArrayList<>(row.size());
            for (String cell : row) escaped.add(escape(cell));
            sb.append(String.join(",", escaped)).append("\r\n");
        }
        return sb.toString();
    }

    private String escape(String value) {
        String v = value == null ? "" : value;
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    private String s(Object value) {
        if (value == null) return "";
        if (value instanceof java.math.BigDecimal bd) return bd.stripTrailingZeros().toPlainString();
        return String.valueOf(value);
    }

    private static final Map<String, Set<String>> TYPE_ROLES = Map.of(
            "elders", Set.of("platform_admin", "institution_manager", "community_social_worker", "health_followup", "service_dispatcher", "data_analyst"),
            "orders", Set.of("platform_admin", "institution_manager", "community_social_worker", "service_dispatcher", "data_analyst"),
            "events", Set.of("platform_admin", "institution_manager", "community_social_worker", "emergency_duty", "data_analyst")
    );

    private static final Map<String, String> TYPE_LABELS = Map.of(
            "elders", "老人档案", "orders", "服务工单", "events", "紧急事件"
    );

    /** 供前端展示导出范围说明，并按岗位给出可导类型，避免点了才报错 */
    public Map<String, Object> capabilities(AuthPrincipal actor) {
        List<Map<String, Object>> types = new ArrayList<>();
        for (String type : List.of("elders", "orders", "events")) {
            if (!TYPE_ROLES.get(type).contains(actor.roleKey())) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", type);
            item.put("label", TYPE_LABELS.get(type));
            types.add(item);
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("role", actor.roleKey());
        map.put("maxRows", MAX_ROWS);
        map.put("types", types);
        map.put("note", "导出字段已按隐私规则收敛：不含住址、联系方式与原始体征；每次导出都会记录操作人与范围。");
        return map;
    }

    public boolean isAdmin(AuthPrincipal actor) {
        return actor != null && ADMIN_ROLES.contains(actor.roleKey());
    }
}
