package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.VitalAbnormal;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface VitalAbnormalMapper extends BaseMapper<VitalAbnormal> {

    /** 指标异常明细（按时间倒序） */
    @Select("SELECT a.id AS abnormalId, a.elder_id AS id, e.name AS name, e.age AS age, e.gender AS gender, " +
            "c.name AS community, a.indicator AS indicator, a.value AS value, " +
            "a.level_name AS level, d.color AS levelColor, a.device AS device, " +
            "DATE_FORMAT(a.check_time, '%Y-%m-%d %H:%i') AS time, COALESCE(f.status, '待核实') AS followupStatus, " +
            "DATE_FORMAT(f.next_followup_date, '%Y-%m-%d') AS nextFollowupDate " +
            "FROM vital_abnormal a " +
            "JOIN elder e ON e.id = a.elder_id " +
            "JOIN community c ON c.id = a.community_id " +
            "LEFT JOIN sys_dict d ON d.dict_type = 'abnormal_level' AND d.name = a.level_name " +
            "LEFT JOIN health_followup_case f ON f.abnormal_id = a.id " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR a.community_id = #{community}) " +
            "ORDER BY a.check_time DESC LIMIT #{size}")
    List<Map<String, Object>> selectAbnormalList(@Param("size") int size, @Param("community") String community);

    /** 异常记录总数 */
    @Select("SELECT COUNT(*) FROM vital_abnormal WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Integer selectTotal(@Param("community") String community);
}
