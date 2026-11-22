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
import com.eldercare.mapper.ExportRequestMapper;
import java.time.LocalDateTime;
import java.util.Base64;
import org.springframework.transaction.annotation.Transactional;

/**
 * 受控导出：只导出白名单字段，按岗位限定可导类型，并在审计表留下「谁在什么时候导了什么范围」。
 */
@Service
@RequiredArgsConstructor
public class ExportService {

    private static final int MAX_ROWS = 5000;
    private static final Set<String> ADMIN_ROLES = Set.of("community_admin");

    private final ExportMapper exportMapper;
    private final AuditService auditService;
    private final ExportRequestMapper exportRequestMapper;

    public record CsvResult(String filename, String content, int rows) {
    }

    public CsvResult export(String type, String community, String keyword, int days, AuthPrincipal actor,
                            HttpServletRequest request) {
        requireRole(actor, ADMIN_ROLES);
        CsvResult csv = buildCsv(type, community, keyword, days, List.of());
        auditService.record(actor, "EXPORT", "export", type, null, community,
                "直接导出" + csv.filename() + "，" + csv.rows() + " 条", request);
        return csv;
    }

    /** 生成 CSV 内容（直出与审批通过后共用） */
    public CsvResult buildCsv(String type, String community, String keyword, int days, List<String> fields) {
        String t = type == null ? "" : type.trim();
        int window = days <= 0 ? 30 : Math.min(days, 365);
        List<String> header = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();
        String label;
        switch (t) {
            case "elders" -> {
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
        return new CsvResult(label + "-" + java.time.LocalDate.now() + ".csv", buildCsvBody(header, rows), rows.size());
    }

    /** 个人账号提交导出申请，等待社区管理员审批 */
    @Transactional
    public Map<String, Object> submitRequest(Map<String, Object> payload, AuthPrincipal actor, HttpServletRequest request) {
        String type = payload == null ? "" : String.valueOf(payload.getOrDefault("type", ""));
        if (!Set.of("elders", "orders", "events").contains(type)) throw new BizException("请选择导出类型");
        String reason = payload == null ? "" : String.valueOf(payload.getOrDefault("reason", "")).trim();
        if (reason.length() < 4) throw new BizException("请填写申请理由（至少 4 个字）");
        String community = payload == null ? null : String.valueOf(payload.getOrDefault("community", ""));
        if (community == null || community.isBlank() || "null".equals(community)) {
            // 个人账号只能申请自己授权范围内的数据，未指定时取其授权社区
            community = actor.hasOrganizationScope()
                    ? null
                    : (actor.communityIds().isEmpty() ? null : actor.communityIds().iterator().next());
        }
        int days = payload == null ? 30 : intOf(payload.get("days"));
        String fields = payload == null ? "" : String.valueOf(payload.getOrDefault("fields", ""));
        String id = "ER" + System.currentTimeMillis();
        exportRequestMapper.insert(id, actor.userId(), actor.displayName(), actor.roleKey(), type, community,
                days <= 0 ? 30 : Math.min(days, 365), fields, reason);
        auditService.record(actor, "EXPORT_REQUEST", "export", type, id, community,
                "提交导出申请：" + type + "，理由：" + reason, request);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("status", "pending");
        result.put("message", "导出申请已提交，等待社区管理员审批。");
        return result;
    }

    /** 导出申请列表：社区管理员看全部，个人账号看自己的 */
    public Map<String, Object> listRequests(String status, AuthPrincipal actor) {
        boolean admin = "community_admin".equals(actor.roleKey());
        String requesterId = admin ? null : actor.userId();
        exportRequestMapper.expireOverdue();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pending", exportRequestMapper.countPending());
        result.put("list", exportRequestMapper.selectList(requesterId, status, 200));
        return result;
    }

    /** 社区管理员审批：通过则生成 CSV 并给一次性下载凭据 */
    @Transactional
    public Map<String, Object> reviewRequest(String id, String action, String note, AuthPrincipal actor, HttpServletRequest request) {
        Map<String, Object> row = exportRequestMapper.selectById(id);
        if (row == null) throw new BizException(404, "导出申请不存在");
        if (!"pending".equals(String.valueOf(row.get("status")))) throw new BizException("该申请已处理");
        boolean approved = "approved".equalsIgnoreCase(action);
        if (!approved && (note == null || note.trim().length() < 4)) throw new BizException("驳回时请填写原因（至少 4 个字）");

        String token = null;
        LocalDateTime expiresAt = null;
        String content = null;
        int rows = 0;
        if (approved) {
            String type = String.valueOf(row.get("type"));
            String community = row.get("communityId") == null ? null : String.valueOf(row.get("communityId"));
            int days = row.get("days") == null ? 30 : intOf(row.get("days"));
            CsvResult csv = buildCsv(type, community, null, days, List.of());
            content = csv.content();
            rows = csv.rows();
            token = newToken();
            expiresAt = LocalDateTime.now().plusHours(24);
        }
        exportRequestMapper.review(id, approved ? "approved" : "rejected", actor.userId(), actor.displayName(),
                note == null ? "" : note, token, expiresAt, content, rows);
        auditService.record(actor, "EXPORT_APPROVE", "export", String.valueOf(row.get("type")), id,
                row.get("communityId") == null ? null : String.valueOf(row.get("communityId")),
                (approved ? "通过导出申请" : "驳回导出申请") + "：" + (note == null ? "" : note), request);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("status", approved ? "approved" : "rejected");
        result.put("rows", rows);
        result.put("message", approved ? "已通过，申请人可在 24 小时内凭链接下载。" : "已驳回，原因已同步给申请人。");
        return result;
    }

    /** 凭一次性令牌下载 */
    public CsvResult downloadByToken(String token, AuthPrincipal actor, HttpServletRequest request) {
        String id = exportRequestMapper.selectIdByToken(token);
        if (id == null) throw new BizException(404, "下载链接已失效或已被使用");
        Map<String, Object> row = exportRequestMapper.selectById(id);
        if (row == null || !actor.userId().equals(String.valueOf(row.get("requesterId")))) {
            throw new BizException(403, "只能下载本人申请的导出文件");
        }
        exportRequestMapper.markDownloaded(id);
        String type = String.valueOf(row.get("type"));
        String label = switch (type) {
            case "elders" -> "老人档案";
            case "orders" -> "服务工单";
            default -> "紧急事件";
        };
        auditService.record(actor, "EXPORT", "export", type, id, null,
                "下载已审批的导出文件：" + type, request);
        return new CsvResult(label + "-" + java.time.LocalDate.now() + ".csv",
                row.get("content") == null ? "" : String.valueOf(row.get("content")),
                row.get("rowsCount") == null ? 0 : intOf(row.get("rowsCount")));
    }

    private int intOf(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String newToken() {
        byte[] bytes = new byte[24];
        new java.security.SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void requireRole(AuthPrincipal actor, Set<String> allowed) {
        if (!allowed.contains(actor.roleKey())) {
            throw new BizException(403, "当前岗位不允许导出该类型数据");
        }
    }

    private String buildCsvBody(List<String> header, List<List<String>> rows) {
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
            "elders", Set.of("community_admin"),
            "orders", Set.of("community_admin"),
            "events", Set.of("community_admin")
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
