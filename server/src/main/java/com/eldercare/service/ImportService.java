package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.common.Nums;
import com.eldercare.mapper.ImportMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CSV 导入：把看板展示的源头明细写回数据库。
 *
 * 逐行校验并返回行号 + 原因；校验失败的行不写入，合法行写入；
 * 任何数据库异常都不捕获，交给 @Transactional 整批回滚，避免半套数据。
 */
@Service
@RequiredArgsConstructor
public class ImportService {

    private final ImportMapper importMapper;
    private final HealthThresholdService thresholds;
    private final AuditService auditService;

    private static final String ROLE_ADMIN = "community_admin";
    private static final int MAX_CONTENT_LENGTH = 5_000_000;

    private static final List<String> SKILL_INDICATORS = List.of(
            "应急处置", "康复护理", "慢病管理", "心理疏导", "沟通协调", "家政照护");

    /** 各导入类型的 CSV 表头（与模板保持一致） */
    private static final Map<String, String[]> HEADERS = new LinkedHashMap<>();
    private static final Map<String, String> LABELS = new LinkedHashMap<>();
    private static final Map<String, String> EXAMPLES = new LinkedHashMap<>();

    static {
        HEADERS.put("health-vitals", new String[]{
                "老人编号", "社区编号", "检查时间", "收缩压", "舒张压", "空腹血糖", "心率", "血氧饱和度", "体重指数", "采集设备"});
        HEADERS.put("health-chronic", new String[]{"老人编号", "慢病名称"});
        HEADERS.put("staff-roster", new String[]{
                "工号", "姓名", "岗位", "社区编号", "年龄", "手机号", "状态", "累计服务单", "平均响应(分钟)", "满意度"});
        HEADERS.put("staff-skill", new String[]{"工号", "技能维度", "评分"});

        LABELS.put("health-vitals", "体征明细");
        LABELS.put("health-chronic", "慢病标签");
        LABELS.put("staff-roster", "人员档案");
        LABELS.put("staff-skill", "人员技能");

        EXAMPLES.put("health-vitals", "E100001,C01,2026-11-23 08:30,136,84,6.1,72,97,23.5,智能血压计");
        EXAMPLES.put("health-chronic", "E100001,高血压");
        EXAMPLES.put("staff-roster", "SF100001,张护工,护理员,C01,42,13800001111,在岗,320,8.5,4.8");
        EXAMPLES.put("staff-skill", "SF100001,应急处置,86.5");
    }

    /** 供前端展示可导入类型；非社区管理员返回空列表 */
    public Map<String, Object> capabilities(AuthPrincipal actor) {
        List<Map<String, Object>> types = new ArrayList<>();
        if (actor != null && ROLE_ADMIN.equals(actor.roleKey())) {
            for (String type : HEADERS.keySet()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("type", type);
                item.put("label", LABELS.get(type));
                types.add(item);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("role", actor == null ? "" : actor.roleKey());
        result.put("types", types);
        result.put("note", "仅社区管理员可导入；逐行校验并返回行号与原因，数据库异常整批回滚。");
        return result;
    }

    /** 模板：UTF-8 BOM + 表头 + 示例行 */
    public String template(String type) {
        String[] header = HEADERS.get(type);
        if (header == null) throw new BizException("不支持的导入类型");
        return "\uFEFF" + String.join(",", header) + "\r\n" + EXAMPLES.get(type) + "\r\n";
    }

    @Transactional
    public Map<String, Object> importCsv(String type, Map<String, Object> payload,
                                         AuthPrincipal actor, HttpServletRequest request) {
        if (actor == null || !ROLE_ADMIN.equals(actor.roleKey())) {
            throw new BizException(403, "仅社区管理员可以导入数据");
        }
        String[] expected = HEADERS.get(type);
        if (expected == null) throw new BizException("不支持的导入类型");

        String filename = payload == null ? "" : String.valueOf(payload.getOrDefault("filename", "")).trim();
        String content = payload == null ? "" : String.valueOf(payload.getOrDefault("content", ""));
        if (content == null || content.isBlank()) throw new BizException("请上传 CSV 文件内容");
        if (content.length() > MAX_CONTENT_LENGTH) throw new BizException("文件过大，请拆分后导入");
        if (content.startsWith("\uFEFF")) content = content.substring(1);

        List<List<String>> rows = parseCsv(content);
        if (rows.isEmpty()) throw new BizException("CSV 内容为空");
        Map<String, Integer> idx = headerIndex(rows.get(0), expected);

        ImportResult result = new ImportResult();
        result.total = rows.size() - 1;
        switch (type) {
            case "health-vitals" -> importVitals(rows, idx, actor, result);
            case "health-chronic" -> importChronic(rows, idx, actor, result);
            case "staff-roster" -> importStaffRoster(rows, idx, actor, result);
            case "staff-skill" -> importStaffSkill(rows, idx, actor, result);
            default -> throw new BizException("不支持的导入类型");
        }

        auditService.record(actor, "IMPORT", "import", type, filename, null,
                "导入" + LABELS.get(type) + "：成功 " + result.success + " 行，跳过 " + result.skipped
                        + " 行，失败 " + result.failed + " 行", request);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("type", type);
        out.put("label", LABELS.get(type));
        out.put("total", result.total);
        out.put("success", result.success);
        out.put("skipped", result.skipped);
        out.put("failed", result.failed);
        out.put("errors", result.errors);
        return out;
    }

    /** 事务已回滚后补写失败审计；审计自身失败只记 warn，不影响异常继续抛出 */
    public void recordFailure(String type, Map<String, Object> payload, AuthPrincipal actor,
                              HttpServletRequest request, Exception error) {
        String filename = payload == null ? "" : String.valueOf(payload.getOrDefault("filename", ""));
        String message = error == null || error.getMessage() == null ? "未知错误" : error.getMessage();
        auditService.record(actor, "IMPORT_FAIL", "import", type, filename, null,
                "导入失败：" + message, request);
    }

    /* ================= 体征明细 ================= */

    private void importVitals(List<List<String>> rows, Map<String, Integer> idx,
                              AuthPrincipal actor, ImportResult result) {
        Set<String> seen = new HashSet<>();
        Set<String> affectedElders = new LinkedHashSet<>();
        Set<DayKey> affectedDays = new LinkedHashSet<>();

        for (int i = 1; i < rows.size(); i++) {
            int line = i + 1;
            List<String> row = rows.get(i);
            try {
                String elderId = required(row, idx, "老人编号");
                String communityId = required(row, idx, "社区编号");
                LocalDateTime checkTime = parseTime(required(row, idx, "检查时间"));
                int sbp = intIn(required(row, idx, "收缩压"), "收缩压", 60, 250);
                int dbp = intIn(required(row, idx, "舒张压"), "舒张压", 30, 150);
                BigDecimal glu = decIn(required(row, idx, "空腹血糖"), "空腹血糖", 2.0, 30.0);
                int hr = intIn(required(row, idx, "心率"), "心率", 30, 220);
                int spo2 = intIn(required(row, idx, "血氧饱和度"), "血氧饱和度", 50, 100);
                BigDecimal bmi = decIn(required(row, idx, "体重指数"), "体重指数", 10.0, 60.0);
                String device = required(row, idx, "采集设备");
                if (device.length() > 16) throw new ValidationException("采集设备长度不能超过 16 个字符");

                Map<String, Object> elder = importMapper.selectElder(elderId);
                if (elder == null) throw new ValidationException("老人编号不存在：" + elderId);
                String elderCommunity = str(elder.get("communityId"));
                if (importMapper.selectCommunityName(communityId) == null) {
                    throw new ValidationException("社区编号不存在：" + communityId);
                }
                if (!communityId.equals(elderCommunity)) {
                    throw new ValidationException("社区编号与老人所属社区不一致");
                }
                requireScope(actor, communityId);

                String key = elderId + "|" + checkTime;
                if (!seen.add(key)) throw new ValidationException("文件内存在重复的体征记录");
                if (importMapper.countVital(elderId, checkTime) > 0) {
                    throw new ValidationException("该老人在该时间已存在体征记录");
                }

                Map<String, Double> values = new LinkedHashMap<>();
                values.put("sbp", (double) sbp);
                values.put("dbp", (double) dbp);
                values.put("glu", glu.doubleValue());
                values.put("hr", (double) hr);
                values.put("spo2", (double) spo2);
                values.put("bmi", bmi.doubleValue());

                List<AbnormalRow> abnormalRows = new ArrayList<>();
                for (HealthThresholdService.Indicator ind : thresholds.indicators()) {
                    double value = values.get(ind.key());
                    if (!thresholds.abnormal(ind.key(), value)) continue;
                    BigDecimal raw = switch (ind.key()) {
                        case "glu" -> glu;
                        case "bmi" -> bmi;
                        default -> BigDecimal.valueOf(value);
                    };
                    abnormalRows.add(new AbnormalRow(ind.name(), ind.key(), raw, thresholds.level(ind.key(), value)));
                }

                importMapper.insertVital(elderId, communityId, checkTime, sbp, dbp, glu, hr, spo2, bmi,
                        abnormalRows.isEmpty() ? 0 : 1, device);
                for (AbnormalRow abnormal : abnormalRows) {
                    importMapper.insertAbnormal(elderId, communityId, checkTime, abnormal.indicator(),
                            abnormal.key(), abnormal.value(), abnormal.level(), device);
                }
                affectedElders.add(elderId);
                affectedDays.add(new DayKey(communityId, checkTime.toLocalDate()));
                result.success++;
            } catch (ValidationException e) {
                result.error(line, e.getMessage());
            }
        }

        for (String elderId : affectedElders) refreshElderSnapshot(elderId);
        for (DayKey day : affectedDays) recomputeDay(day);
    }

    /** 最新一条体征回写到 elder；若早于档案最近监测日期则保持档案不变 */
    private void refreshElderSnapshot(String elderId) {
        Map<String, Object> latest = importMapper.selectLatestVital(elderId);
        if (latest == null) return;
        Map<String, Object> elder = importMapper.selectElder(elderId);
        if (elder == null) return;

        LocalDateTime checkTime = toLocalDateTime(latest.get("checkTime"));
        LocalDate lastCheck = toLocalDate(elder.get("lastCheck"));
        if (checkTime == null) return;
        if (lastCheck != null && checkTime.toLocalDate().isBefore(lastCheck)) return;

        int sbp = Nums.i(latest.get("sbp"));
        int dbp = Nums.i(latest.get("dbp"));
        BigDecimal glu = dec(latest.get("glu"));
        int hr = Nums.i(latest.get("hr"));
        int spo2 = Nums.i(latest.get("spo2"));
        BigDecimal bmi = dec(latest.get("bmi"));

        int sbpAbn = thresholds.flag("sbp", sbp);
        int dbpAbn = thresholds.flag("dbp", dbp);
        int gluAbn = thresholds.flag("glu", glu.doubleValue());
        int hrAbn = thresholds.flag("hr", hr);
        int spo2Abn = thresholds.flag("spo2", spo2);
        int bmiAbn = thresholds.flag("bmi", bmi.doubleValue());
        int abnormalFlag = (sbpAbn + dbpAbn + gluAbn + hrAbn + spo2Abn + bmiAbn) > 0 ? 1 : 0;

        importMapper.updateElderSnapshot(elderId, sbp, dbp, glu, hr, spo2, bmi,
                sbpAbn, dbpAbn, gluAbn, hrAbn, spo2Abn, bmiAbn, abnormalFlag,
                checkTime.toLocalDate());
    }

    /** 用当日 vital_sign 重算 6 项日统计并 upsert */
    private void recomputeDay(DayKey day) {
        LocalDateTime start = day.date().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        List<Map<String, Object>> rows = importMapper.selectVitalByDay(day.communityId(), start, end);
        if (rows.isEmpty()) return;

        int sample = rows.size();
        for (HealthThresholdService.Indicator ind : thresholds.indicators()) {
            double sum = 0;
            int abnormal = 0;
            for (Map<String, Object> row : rows) {
                double value = Nums.d(row.get(ind.key()));
                sum += value;
                if (thresholds.abnormal(ind.key(), value)) abnormal++;
            }
            BigDecimal avg = BigDecimal.valueOf(sum / sample).setScale(2, RoundingMode.HALF_UP);
            importMapper.upsertDailyStat(day.date(), day.communityId(), ind.key(), sample, abnormal, avg);
        }
    }

    /* ================= 慢病标签 ================= */

    private void importChronic(List<List<String>> rows, Map<String, Integer> idx,
                               AuthPrincipal actor, ImportResult result) {
        for (int i = 1; i < rows.size(); i++) {
            int line = i + 1;
            List<String> row = rows.get(i);
            try {
                String elderId = required(row, idx, "老人编号");
                String name = required(row, idx, "慢病名称");
                if (name.length() > 32) throw new ValidationException("慢病名称长度不能超过 32 个字符");

                Map<String, Object> elder = importMapper.selectElder(elderId);
                if (elder == null) throw new ValidationException("老人编号不存在：" + elderId);
                requireScope(actor, str(elder.get("communityId")));

                if (importMapper.countChronic(elderId, name) > 0) {
                    // 老人 + 名称幂等：已存在视为跳过
                    result.skipped++;
                    continue;
                }
                importMapper.insertChronic(elderId, name);
                result.success++;
            } catch (ValidationException e) {
                result.error(line, e.getMessage());
            }
        }
    }

    /* ================= 人员档案 ================= */

    private void importStaffRoster(List<List<String>> rows, Map<String, Integer> idx,
                                   AuthPrincipal actor, ImportResult result) {
        Set<String> roles = new HashSet<>(importMapper.selectStaffRoles());
        for (int i = 1; i < rows.size(); i++) {
            int line = i + 1;
            List<String> row = rows.get(i);
            try {
                String id = required(row, idx, "工号");
                String name = required(row, idx, "姓名");
                String role = required(row, idx, "岗位");
                String communityId = required(row, idx, "社区编号");
                int age = intIn(required(row, idx, "年龄"), "年龄", 18, 80);
                String phone = required(row, idx, "手机号");
                String status = required(row, idx, "状态");

                if (id.length() > 16) throw new ValidationException("工号长度不能超过 16 个字符");
                if (name.length() > 32) throw new ValidationException("姓名长度不能超过 32 个字符");
                if (phone.length() > 20) throw new ValidationException("手机号长度不能超过 20 个字符");
                if (!roles.contains(role)) throw new ValidationException("岗位不存在：" + role);
                if (!"在岗".equals(status) && !"休息".equals(status)) {
                    throw new ValidationException("状态仅支持 在岗 / 休息");
                }
                if (importMapper.selectCommunityName(communityId) == null) {
                    throw new ValidationException("社区编号不存在：" + communityId);
                }
                requireScope(actor, communityId);

                Map<String, Object> existing = importMapper.selectStaff(id);
                String totalOrdersText = cell(row, idx, "累计服务单");
                int totalOrders = totalOrdersText.isEmpty()
                        ? (existing == null ? 0 : Nums.i(existing.get("totalOrders")))
                        : intIn(totalOrdersText, "累计服务单", 0, 100000);
                String avgResponseText = cell(row, idx, "平均响应(分钟)");
                BigDecimal avgResponse = avgResponseText.isEmpty()
                        ? (existing == null ? BigDecimal.ZERO : dec(existing.get("avgResponse")))
                        : decIn(avgResponseText, "平均响应(分钟)", 0, 180);
                String satisfactionText = cell(row, idx, "满意度");
                BigDecimal satisfaction = satisfactionText.isEmpty()
                        ? (existing == null ? BigDecimal.ZERO : dec(existing.get("satisfaction")))
                        : decIn(satisfactionText, "满意度", 0, 5);

                importMapper.upsertStaff(id, name, role, communityId, age, phone, totalOrders,
                        avgResponse, satisfaction, status, "在岗".equals(status) ? 1 : 0);
                result.success++;
            } catch (ValidationException e) {
                result.error(line, e.getMessage());
            }
        }
    }

    /* ================= 人员技能 ================= */

    private void importStaffSkill(List<List<String>> rows, Map<String, Integer> idx,
                                  AuthPrincipal actor, ImportResult result) {
        for (int i = 1; i < rows.size(); i++) {
            int line = i + 1;
            List<String> row = rows.get(i);
            try {
                String staffId = required(row, idx, "工号");
                String indicator = required(row, idx, "技能维度");
                BigDecimal score = decIn(required(row, idx, "评分"), "评分", 0, 100);
                if (!SKILL_INDICATORS.contains(indicator)) {
                    throw new ValidationException("技能维度不存在：" + indicator);
                }

                Map<String, Object> staff = importMapper.selectStaff(staffId);
                if (staff == null) throw new ValidationException("工号不存在：" + staffId);
                requireScope(actor, str(staff.get("communityId")));

                String roleName = str(staff.get("roleName"));
                Long skillId = importMapper.selectSkillId(staffId, indicator);
                if (skillId == null) {
                    importMapper.insertSkill(staffId, roleName, indicator, score);
                } else {
                    importMapper.updateSkill(skillId, roleName, score);
                }
                result.success++;
            } catch (ValidationException e) {
                result.error(line, e.getMessage());
            }
        }
    }

    /* ================= 解析与校验工具 ================= */

    /** 解析 CSV，支持双引号包裹、转义引号与 CRLF；空白行跳过 */
    private List<List<String>> parseCsv(String content) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < content.length() && content.charAt(i + 1) == '\n') i++;
                row.add(cell.toString());
                cell.setLength(0);
                if (!isBlankRow(row)) rows.add(row);
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
        }
        row.add(cell.toString());
        if (!isBlankRow(row)) rows.add(row);
        return rows;
    }

    private boolean isBlankRow(List<String> row) {
        for (String cell : row) {
            if (cell != null && !cell.trim().isEmpty()) return false;
        }
        return true;
    }

    private Map<String, Integer> headerIndex(List<String> header, String[] expected) {
        List<String> actual = new ArrayList<>();
        for (String h : header) actual.add(h == null ? "" : h.trim());
        Set<String> expectedSet = new HashSet<>(List.of(expected));
        if (actual.size() != expected.length || !new HashSet<>(actual).equals(expectedSet)) {
            throw new BizException("CSV 表头与模板不一致，请下载模板后按格式填写");
        }
        Map<String, Integer> idx = new HashMap<>();
        for (int i = 0; i < actual.size(); i++) idx.put(actual.get(i), i);
        return idx;
    }

    private String cell(List<String> row, Map<String, Integer> idx, String name) {
        Integer i = idx.get(name);
        if (i == null || i >= row.size()) return "";
        String value = row.get(i);
        return value == null ? "" : value.trim();
    }

    private String required(List<String> row, Map<String, Integer> idx, String name) {
        String value = cell(row, idx, name);
        if (value.isEmpty()) throw new ValidationException("缺少" + name);
        return value;
    }

    private int intIn(String value, String label, int min, int max) {
        int n;
        try {
            n = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(label + "必须是整数");
        }
        if (n < min || n > max) throw new ValidationException(label + "需在 " + min + "-" + max + " 之间");
        return n;
    }

    private BigDecimal decIn(String value, String label, double min, double max) {
        BigDecimal b;
        try {
            b = new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(label + "必须是数字");
        }
        double d = b.doubleValue();
        if (d < min || d > max) throw new ValidationException(label + "需在 " + min + "-" + max + " 之间");
        return b.setScale(1, RoundingMode.HALF_UP);
    }

    private LocalDateTime parseTime(String value) {
        String text = value.trim().replace('T', ' ');
        try {
            if (text.length() == 10) return LocalDate.parse(text).atStartOfDay();
            if (text.length() == 16) return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            String normalized = text.length() > 19 ? text.substring(0, 19) : text;
            return LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (DateTimeParseException e) {
            throw new ValidationException("检查时间格式应为 yyyy-MM-dd HH:mm");
        }
    }

    private void requireScope(AuthPrincipal actor, String communityId) {
        if (actor == null) throw new ValidationException("缺少登录身份");
        if (actor.hasOrganizationScope()) return;
        if (communityId == null || !actor.communityIds().contains(communityId)) {
            throw new ValidationException("超出授权社区范围：" + communityId);
        }
    }

    private String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private BigDecimal dec(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal b) return b;
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private LocalDate toLocalDate(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDate d) return d;
        if (value instanceof java.sql.Date d) return d.toLocalDate();
        if (value instanceof java.util.Date d) {
            return d.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        }
        String text = String.valueOf(value);
        return text.length() >= 10 ? LocalDate.parse(text.substring(0, 10)) : null;
    }

    private LocalDateTime toLocalDateTime(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDateTime t) return t;
        if (value instanceof java.sql.Timestamp t) return t.toLocalDateTime();
        if (value instanceof java.util.Date d) {
            return LocalDateTime.ofInstant(d.toInstant(), java.time.ZoneId.systemDefault());
        }
        String text = String.valueOf(value).replace('T', ' ');
        if (text.length() == 10) return LocalDate.parse(text).atStartOfDay();
        String normalized = text.length() > 19 ? text.substring(0, 19) : text;
        return LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /* ================= 内部类型 ================= */

    private record DayKey(String communityId, LocalDate date) {
    }

    private record AbnormalRow(String indicator, String key, BigDecimal value, String level) {
    }

    private static class ValidationException extends RuntimeException {
        ValidationException(String message) {
            super(message);
        }
    }

    private static class ImportResult {
        int total;
        int success;
        int skipped;
        int failed;
        final List<Map<String, Object>> errors = new ArrayList<>();

        void error(int line, String reason) {
            failed++;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("line", line);
            item.put("reason", reason);
            errors.add(item);
        }
    }
}
