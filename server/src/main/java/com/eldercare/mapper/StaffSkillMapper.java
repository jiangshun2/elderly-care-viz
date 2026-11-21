package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.StaffSkill;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface StaffSkillMapper extends BaseMapper<StaffSkill> {

    /** 各岗位技能均分（雷达图） */
    @Select("SELECT ss.role_name AS role, ss.indicator AS indicator, ROUND(AVG(ss.score), 1) AS score " +
            "FROM staff_skill ss JOIN staff s ON s.id=ss.staff_id WHERE " +
            "(#{community} IS NULL OR #{community} = '' OR s.community_id = #{community}) " +
            "GROUP BY ss.role_name, ss.indicator")
    List<Map<String, Object>> selectSkillAvg(@Param("community") String community);
}
