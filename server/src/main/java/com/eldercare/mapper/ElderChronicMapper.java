package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.ElderChronic;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface ElderChronicMapper extends BaseMapper<ElderChronic> {

    /** 慢病构成 */
    @Select("SELECT ec.chronic_name AS name, COUNT(*) AS value FROM elder_chronic ec " +
            "JOIN elder e ON e.id = ec.elder_id WHERE (#{community} IS NULL OR #{community} = '' OR e.community_id = #{community}) " +
            "GROUP BY ec.chronic_name ORDER BY value DESC")
    List<Map<String, Object>> selectDistribution(@Param("community") String community);

    /** 合并两种及以上慢病人数 */
    @Select("SELECT COUNT(*) FROM (SELECT ec.elder_id FROM elder_chronic ec JOIN elder e ON e.id=ec.elder_id " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR e.community_id = #{community}) " +
            "GROUP BY ec.elder_id HAVING COUNT(DISTINCT ec.chronic_name) >= 2) t")
    Integer selectMultiChronic(@Param("community") String community);

    /** 规范管理人数：近 90 天内有监测记录的慢病老人 */
    @Select("SELECT COUNT(DISTINCT ec.elder_id) FROM elder_chronic ec JOIN elder e ON e.id = ec.elder_id " +
            "WHERE e.last_check >= DATE_SUB(CURDATE(), INTERVAL 90 DAY) AND " +
            "(#{community} IS NULL OR #{community} = '' OR e.community_id = #{community})")
    Integer selectManaged(@Param("community") String community);

    /** 慢病标签总数 */
    @Select("SELECT COUNT(*) FROM elder_chronic")
    Integer selectTotalTags();
}
