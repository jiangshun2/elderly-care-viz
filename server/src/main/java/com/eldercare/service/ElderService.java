package com.eldercare.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eldercare.common.BizException;
import com.eldercare.entity.Elder;
import com.eldercare.entity.ElderChronic;
import com.eldercare.mapper.CommunityMapper;
import com.eldercare.mapper.ElderChronicMapper;
import com.eldercare.mapper.ElderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.eldercare.common.Nums.i;

/**
 * 老人健康档案
 */
@Service
@RequiredArgsConstructor
public class ElderService {

    private final ElderMapper elderMapper;
    private final ElderChronicMapper chronicMapper;
    private final CommunityMapper communityMapper;

    /** 档案列表 */
    public Map<String, Object> list(int size, String community, String keyword) {
        int limit = size <= 0 ? 60 : Math.min(size, 500);
        List<Map<String, Object>> rows = elderMapper.selectElderList(community, keyword, limit);

        List<Map<String, Object>> list = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.put("tags", HealthService.splitTags(row.get("tags")));
            list.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", i(elderMapper.selectElderCount(community, keyword)));
        result.put("stats", elderMapper.selectArchiveStats(community));
        result.put("list", list);
        return result;
    }

    /** 老人详情 */
    public Map<String, Object> detail(String id) {
        Elder elder = elderMapper.selectById(id);
        if (elder == null) {
            throw new BizException(404, "老人档案不存在：" + id);
        }
        List<ElderChronic> chronics = chronicMapper.selectList(
                new LambdaQueryWrapper<ElderChronic>().eq(ElderChronic::getElderId, id));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", elder.getId());
        result.put("name", elder.getName());
        result.put("gender", elder.getGender());
        result.put("age", elder.getAge());
        result.put("address", elder.getAddress());
        result.put("living", elder.getLiving());
        result.put("score", elder.getScore());
        result.put("riskScore", elder.getRiskScore());
        result.put("riskLevel", elder.getRiskLevel());
        result.put("tags", chronics.stream().map(ElderChronic::getChronicName).toList());
        result.put("sbp", elder.getSbp());
        result.put("dbp", elder.getDbp());
        result.put("glu", elder.getGlu());
        result.put("hr", elder.getHr());
        result.put("spo2", elder.getSpo2());
        result.put("bmi", elder.getBmi());
        result.put("device", elder.getDeviceBound());
        result.put("lastCheck", elder.getLastCheck());
        result.put("community", communityMapper.selectById(elder.getCommunityId()).getName());
        return result;
    }
}
