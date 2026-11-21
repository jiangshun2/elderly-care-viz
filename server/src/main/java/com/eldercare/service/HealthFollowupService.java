package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.dto.HealthFollowupActionRequest;
import com.eldercare.mapper.HealthFollowupMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class HealthFollowupService {
    private final HealthFollowupMapper mapper;

    @Transactional
    public void apply(long id, String community, AuthPrincipal actor, HealthFollowupActionRequest input) {
        if (input == null) throw new BizException("请填写随访操作");
        String action = clean(input.getAction());
        String note = clean(input.getNote());
        if (note.length() < 4 || note.length() > 500) throw new BizException("处理说明需为 4 至 500 个字符");
        Map<String,Object> abnormal = mapper.lockAbnormal(id, community);
        if (abnormal == null) throw new BizException(404, "未找到当前授权范围内的异常记录");
        mapper.createCaseIfMissing(id, abnormal.get("elderId"), abnormal.get("communityId"));
        String from = mapper.lockCaseStatus(id);
        String to;
        Set<String> discardable = Set.of("待核实", "待联系");
        String contact = clean(input.getContactTarget());
        String referral = clean(input.getReferralTo());
        String nextDate = clean(input.getNextFollowupDate());
        switch (action) {
            case "VERIFY" -> { require(from, "待核实"); to = "待联系"; }
            case "CONTACT" -> { require(from, "待联系"); if (!Set.of("本人", "家属", "监护人", "其他").contains(contact)) throw new BizException("请选择联系对象"); to = "已联系待随访"; }
            case "START" -> { require(from, "已联系待随访"); to = "随访中"; }
            case "REFER" -> { require(from, "随访中"); if (referral.isBlank()) throw new BizException("请填写转介去向"); to = "已转介"; }
            case "OBSERVE" -> { require(from, "随访中"); validateDate(nextDate); to = "持续观察"; }
            case "RESOLVE" -> { if (!Set.of("随访中", "已转介", "持续观察").contains(from)) throw conflict(); to = "已处理"; }
            case "FALSE_ALERT" -> { if (!discardable.contains(from)) throw conflict(); to = "误报"; }
            case "DUPLICATE" -> { if (!discardable.contains(from)) throw conflict(); to = "重复"; }
            default -> throw new BizException("不支持的随访操作");
        }
        if (mapper.updateStatus(id, from, to, actor.userId(), nextDate.isBlank() ? null : nextDate) != 1) throw conflict();
        if (mapper.insertAction(id, action, from, to, actor.userId(), actor.displayName(), contact.isBlank()?null:contact, referral.isBlank()?null:referral, nextDate.isBlank()?null:nextDate, note) != 1) throw new BizException("无法记录随访操作历史");
    }

    public List<Map<String,Object>> history(long id, String community) {
        Map<String,Object> abnormal = mapper.selectAbnormal(id, community);
        if (abnormal == null) throw new BizException(404, "未找到当前授权范围内的异常记录");
        return mapper.history(id);
    }
    private static String clean(String s) { return s == null ? "" : s.trim(); }
    private static void require(String actual, String expected) { if (!expected.equals(actual)) throw conflict(); }
    private static BizException conflict() { return new BizException(409, "随访状态已变化或当前状态不允许此操作，请刷新后重试"); }
    private static void validateDate(String value) { try { LocalDate date=LocalDate.parse(value); if(date.isBefore(LocalDate.now())) throw new IllegalArgumentException(); } catch(Exception e) { throw new BizException("下次随访日期须为今天或之后的有效日期"); } }
}
