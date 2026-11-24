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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import org.springframework.transaction.annotation.Transactional;

import static com.eldercare.common.Nums.i;
import static com.eldercare.common.Nums.pct;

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
    private final HealthService healthService;
    private final StaffService staffService;

    public record CsvResult(String filename, String content, int rows) {
    }

    /** CSV 分节：看板导出把每块图表数据放在独立小节里，保留各自的列名 */
    private record Section(String title, List<String> header, List<List<String>> rows) {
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
            case "health" -> {
                return healthCsv(community, window);
            }
            case "staff" -> {
                return staffCsv(community, window);
            }
            default -> throw new BizException("不支持的导出类型");
        }
        return new CsvResult(label + "-" + java.time.LocalDate.now() + ".csv", buildCsvBody(header, rows), rows.size());
    }

    /** 健康指标分析看板：按页面各图表面板分节导出，指标口径直接复用 HealthService */
    private CsvResult healthCsv(String community, int days) {
        Map<String, Object> summary = healthService.summary(community);
        Map<String, Object> chronic = healthService.chronicDisease(community);
        Map<String, Object> age = healthService.ageProfile(community);
        Map<String, Object> compare = healthService.communityCompare(community);
        Map<String, Object> trend = healthService.indicatorTrend(days, community);
        Map<String, Object> abnormal = healthService.abnormalList(60, community);

        List<Section> sections = new ArrayList<>();
        sections.add(scopeSection("健康指标分析", community, days));

        int totalElders = i(summary.get("totalElders"));
        List<List<String>> overview = new ArrayList<>();
        overview.add(List.of("健康档案建档", String.valueOf(i(summary.get("monitored"))), "人"));
        overview.add(List.of("指标异常人群", String.valueOf(i(summary.get("abnormalPeople"))), "人"));
        overview.add(List.of("控制不佳人群", String.valueOf(i(summary.get("uncontrolled"))), "人"));
        overview.add(List.of("慢病规范管理", String.valueOf(i(chronic.get("managed"))), "人"));
        overview.add(List.of("监测覆盖率", num(pct(i(summary.get("monitored")), totalElders)), "%"));
        overview.add(List.of("异常人群占比", num(pct(i(summary.get("abnormalPeople")), totalElders)), "%"));
        overview.add(List.of("慢病规范管理占比", num(pct(i(chronic.get("managed")), i(chronic.get("total")))), "%"));
        sections.add(new Section("核心指标", List.of("指标", "数值", "单位"), overview));

        List<String> dates = strings(trend.get("dates"));
        List<Map<String, Object>> trendSeries = maps(trend.get("series"));
        List<String> trendHeader = new ArrayList<>();
        trendHeader.add("日期");
        for (Map<String, Object> series : trendSeries) trendHeader.add(s(series.get("name")) + "(%)");
        List<List<String>> trendRows = new ArrayList<>();
        for (int idx = 0; idx < dates.size(); idx++) {
            List<String> row = new ArrayList<>();
            row.add(dates.get(idx));
            for (Map<String, Object> series : trendSeries) {
                List<Double> data = doubles(series.get("data"));
                row.add(idx < data.size() ? num(data.get(idx)) : "");
            }
            trendRows.add(row);
        }
        sections.add(new Section("六大健康指标异常率趋势（近 " + days + " 天）", trendHeader, trendRows));

        List<List<String>> chronicRows = new ArrayList<>();
        for (Map<String, Object> item : maps(chronic.get("list"))) {
            chronicRows.add(List.of(s(item.get("name")), String.valueOf(i(item.get("value"))), num(item.get("percent"))));
        }
        sections.add(new Section("慢病患病构成", List.of("慢病类型", "患病人次", "占比(%)"), chronicRows));

        List<List<String>> ageRows = new ArrayList<>();
        for (Map<String, Object> item : maps(age.get("data"))) {
            ageRows.add(List.of(s(item.get("name")), String.valueOf(i(item.get("count"))),
                    num(item.get("score")), num(item.get("abnormalRate"))));
        }
        sections.add(new Section("各年龄段健康画像", List.of("年龄段", "在册人数", "健康评分", "异常率(%)"), ageRows));

        List<List<String>> compareRows = new ArrayList<>();
        for (Map<String, Object> item : maps(compare.get("communities"))) {
            compareRows.add(List.of(s(item.get("name")), String.valueOf(i(item.get("elders"))),
                    num(item.get("abnormalRate")), num(item.get("avgSbp")), num(item.get("avgGlu")),
                    String.valueOf(i(item.get("highRisk"))), num(item.get("coverage"))));
        }
        sections.add(new Section("各社区健康对比", List.of("社区", "在册老人", "异常率(%)", "平均收缩压(mmHg)",
                "平均血糖(mmol/L)", "高危人数", "干预覆盖率(%)"), compareRows));

        List<List<String>> abnormalRows = new ArrayList<>();
        for (Map<String, Object> item : maps(abnormal.get("list"))) {
            abnormalRows.add(List.of(s(item.get("name")), s(item.get("age")), s(item.get("community")),
                    s(item.get("indicator")), s(item.get("value")), s(item.get("level")), s(item.get("device")),
                    s(item.get("time")), s(item.get("followupStatus"))));
        }
        sections.add(new Section("异常指标明细（页面展示前 60 条）",
                List.of("姓名", "年龄", "社区", "异常指标", "测量值", "程度", "采集设备", "触发时间", "随访状态"), abnormalRows));

        String content = buildSectionedCsv(sections);
        return new CsvResult("健康指标分析-" + LocalDate.now() + ".csv", content, abnormalRows.size());
    }

    /** 人员分布与响应看板：同样按页面图表面板分节导出 */
    private CsvResult staffCsv(String community, int days) {
        Map<String, Object> overview = staffService.overview(community);
        Map<String, Object> distribution = staffService.distribution(community);
        Map<String, Object> response = staffService.responseTime(community);
        Map<String, Object> load = staffService.loadSatisfaction(community);
        Map<String, Object> skill = staffService.skillRadar(community);
        Map<String, Object> roster = staffService.staffList(60, community);

        List<Section> sections = new ArrayList<>();
        sections.add(scopeSection("人员分布与响应", community, days));

        int total = i(overview.get("total"));
        List<List<String>> overviewRows = new ArrayList<>();
        overviewRows.add(List.of("服务人员总数", String.valueOf(total), "人"));
        overviewRows.add(List.of("当前在岗", String.valueOf(i(overview.get("onDuty"))), "人"));
        overviewRows.add(List.of("在岗率", num(pct(i(overview.get("onDuty")), total)), "%"));
        overviewRows.add(List.of("平均响应时长", num(overview.get("avgResponse")), "分钟"));
        overviewRows.add(List.of("5 分钟达标率", num(overview.get("reachRate")), "%"));
        overviewRows.add(List.of("人均日均服务单量", num(overview.get("avgOrdersPerDay")), "单"));
        overviewRows.add(List.of("平均服务半径", num(overview.get("avgRadius")), "米"));
        overviewRows.add(List.of("平均满意度", num(overview.get("avgSatisfaction")), "分"));
        sections.add(new Section("核心指标", List.of("指标", "数值", "单位"), overviewRows));

        List<List<String>> configRows = new ArrayList<>();
        for (Map<String, Object> item : maps(distribution.get("communities"))) {
            configRows.add(List.of(s(item.get("name")), String.valueOf(i(item.get("staff"))),
                    String.valueOf(i(item.get("need"))), String.valueOf(i(item.get("gap"))),
                    String.valueOf(i(item.get("onDuty"))), num(item.get("coverage")), num(item.get("avgResponse"))));
        }
        sections.add(new Section("各社区人员配置与服务需求匹配",
                List.of("社区", "实际配置", "人员需求", "人力缺口", "在岗人数", "需求覆盖率(%)", "平均响应(分钟)"), configRows));

        List<List<String>> roleRows = new ArrayList<>();
        for (Map<String, Object> item : maps(overview.get("roles"))) {
            roleRows.add(List.of(s(item.get("name")), String.valueOf(i(item.get("base"))), num(item.get("percent"))));
        }
        sections.add(new Section("服务人员岗位构成", List.of("岗位", "人数", "占比(%)"), roleRows));

        List<String> categories = strings(response.get("categories"));
        List<List<Double>> boxData = doubleLists(response.get("boxData"));
        List<List<String>> boxRows = new ArrayList<>();
        for (int idx = 0; idx < categories.size(); idx++) {
            List<Double> box = idx < boxData.size() ? boxData.get(idx) : List.of();
            boxRows.add(List.of(categories.get(idx),
                    box.size() > 0 ? num(box.get(0)) : "", box.size() > 1 ? num(box.get(1)) : "",
                    box.size() > 2 ? num(box.get(2)) : "", box.size() > 3 ? num(box.get(3)) : "",
                    box.size() > 4 ? num(box.get(4)) : ""));
        }
        sections.add(new Section("各社区响应时长分布",
                List.of("社区", "最快(分钟)", "下四分位(分钟)", "中位数(分钟)", "上四分位(分钟)", "最慢(分钟)"), boxRows));

        List<List<String>> loadRows = new ArrayList<>();
        for (Map<String, Object> item : maps(load.get("data"))) {
            List<Double> value = doubles(item.get("value"));
            loadRows.add(List.of(s(item.get("name")), s(item.get("role")), s(item.get("community")),
                    value.size() > 0 ? num(value.get(0)) : "", value.size() > 1 ? num(value.get(1)) : ""));
        }
        sections.add(new Section("人员负荷与满意度关系", List.of("姓名", "岗位", "社区", "日均服务单量", "满意度"), loadRows));

        List<String> indicators = strings(skill.get("indicators"));
        List<String> skillHeader = new ArrayList<>();
        skillHeader.add("岗位");
        skillHeader.addAll(indicators);
        List<List<String>> skillRows = new ArrayList<>();
        for (Map<String, Object> series : maps(skill.get("series"))) {
            List<Double> value = doubles(series.get("data"));
            List<String> row = new ArrayList<>();
            row.add(s(series.get("name")));
            for (int idx = 0; idx < indicators.size(); idx++) {
                row.add(idx < value.size() ? num(value.get(idx)) : "");
            }
            skillRows.add(row);
        }
        sections.add(new Section("岗位技能雷达", skillHeader, skillRows));

        List<List<String>> rosterRows = new ArrayList<>();
        for (Map<String, Object> item : maps(roster.get("list"))) {
            // 联系方式按导出隐私规则收敛，不进入文件
            rosterRows.add(List.of(s(item.get("id")), s(item.get("name")), s(item.get("role")),
                    s(item.get("community")), s(item.get("age")), String.valueOf(i(item.get("orders"))),
                    num(item.get("response")), num(item.get("satisfaction")), s(item.get("status"))));
        }
        sections.add(new Section("服务人员档案（页面展示前 60 人）",
                List.of("工号", "姓名", "岗位", "所属社区", "年龄", "累计服务单", "平均响应(分)", "满意度", "状态"), rosterRows));

        String content = buildSectionedCsv(sections);
        return new CsvResult("人员分布与响应-" + LocalDate.now() + ".csv", content, rosterRows.size());
    }

    /** 文件头部的导出说明，明确本次导出的社区与时间范围 */
    private Section scopeSection(String board, String community, int days) {
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("数据看板", board));
        rows.add(List.of("社区范围", communityLabel(community)));
        rows.add(List.of("时间范围", "近 " + days + " 天"));
        rows.add(List.of("导出时间", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))));
        return new Section("导出说明", List.of("项目", "内容"), rows);
    }

    private String communityLabel(String community) {
        if (community == null || community.isBlank()) return "全部社区（当前授权范围）";
        String name = exportMapper.selectCommunityName(community);
        return name == null || name.isBlank() ? community : name;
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
            case "health" -> "健康指标分析";
            case "staff" -> "人员分布与响应";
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
        appendBlock(sb, header, rows);
        return sb.toString();
    }

    /** 多节 CSV：每节一条标题行 + 自己的表头与数据，Excel 打开后分段可读 */
    private String buildSectionedCsv(List<Section> sections) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        boolean first = true;
        for (Section section : sections) {
            if (!first) sb.append("\r\n");
            first = false;
            sb.append(escape(section.title())).append("\r\n");
            appendBlock(sb, section.header(), section.rows());
        }
        return sb.toString();
    }

    private void appendBlock(StringBuilder sb, List<String> header, List<List<String>> rows) {
        sb.append(joinCsv(header)).append("\r\n");
        for (List<String> row : rows) sb.append(joinCsv(row)).append("\r\n");
    }

    private String joinCsv(List<String> cells) {
        StringBuilder line = new StringBuilder();
        for (int idx = 0; idx < cells.size(); idx++) {
            if (idx > 0) line.append(',');
            line.append(escape(cells.get(idx)));
        }
        return line.toString();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> maps(Object value) {
        return value instanceof List ? (List<Map<String, Object>>) value : List.of();
    }

    @SuppressWarnings("unchecked")
    private List<String> strings(Object value) {
        return value instanceof List ? (List<String>) value : List.of();
    }

    @SuppressWarnings("unchecked")
    private List<Double> doubles(Object value) {
        return value instanceof List ? (List<Double>) value : List.of();
    }

    @SuppressWarnings("unchecked")
    private List<List<Double>> doubleLists(Object value) {
        return value instanceof List ? (List<List<Double>>) value : List.of();
    }

    /** 与看板展示对齐：整数不带小数点，小数保留一位 */
    private String num(Object value) {
        if (value == null) return "";
        double d = com.eldercare.common.Nums.d(value);
        if (d == Math.rint(d) && !Double.isInfinite(d)) return String.valueOf((long) d);
        return String.valueOf(com.eldercare.common.Nums.r1(d));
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
            "events", Set.of("community_admin"),
            "health", Set.of("community_admin"),
            "staff", Set.of("community_admin")
    );

    private static final Map<String, String> TYPE_LABELS = Map.of(
            "elders", "老人档案", "orders", "服务工单", "events", "紧急事件",
            "health", "健康指标分析", "staff", "人员分布与响应"
    );

    /** 供前端展示导出范围说明，并按岗位给出可导类型，避免点了才报错 */
    public Map<String, Object> capabilities(AuthPrincipal actor) {
        List<Map<String, Object>> types = new ArrayList<>();
        for (String type : List.of("elders", "orders", "events", "health", "staff")) {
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
