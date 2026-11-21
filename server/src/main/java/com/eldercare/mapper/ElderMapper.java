package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.Elder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ElderMapper extends BaseMapper<Elder> {

    /** 健康总览聚合（人数、监测、均值、异常人群、控制不佳） */
    @Select("SELECT COUNT(*) AS totalElders, " +
            "SUM(monitored) AS monitored, SUM(archived) AS archived, " +
            "SUM(abnormal_flag) AS abnormalPeople, " +
            "SUM(CASE WHEN sbp >= 160 OR glu >= 9.0 THEN 1 ELSE 0 END) AS uncontrolled, " +
            "ROUND(AVG(sbp), 1) AS avgSystolic, ROUND(AVG(dbp), 1) AS avgDiastolic, " +
            "ROUND(AVG(glu), 1) AS avgGlucose, ROUND(AVG(hr), 1) AS avgHeartRate, " +
            "ROUND(AVG(spo2), 1) AS avgSpo2 " +
            "FROM elder WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectHealthAgg(@Param("community") String community);

    /** 各指标异常人数（最近一次监测） */
    @Select("SELECT SUM(sbp_abn) AS sbp, SUM(dbp_abn) AS dbp, SUM(glu_abn) AS glu, " +
            "SUM(hr_abn) AS hr, SUM(spo2_abn) AS spo2, SUM(bmi_abn) AS bmi FROM elder " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Map<String, Object> selectIndicatorFlags(@Param("community") String community);

    /** 年龄分段画像 */
    @Select("SELECT t.age_group AS name, COUNT(*) AS `count`, ROUND(AVG(t.score), 1) AS score, " +
            "ROUND(SUM(t.abnormal_flag) / COUNT(*) * 100, 1) AS abnormalRate, " +
            "ROUND(AVG(t.sbp), 0) AS avgSbp, ROUND(AVG(t.glu), 1) AS avgGlu, ROUND(AVG(t.hr), 0) AS avgHr " +
            "FROM (SELECT *, CASE " +
            "  WHEN age < 65 THEN '60-64岁' WHEN age < 70 THEN '65-69岁' WHEN age < 75 THEN '70-74岁' " +
            "  WHEN age < 80 THEN '75-79岁' WHEN age < 85 THEN '80-84岁' ELSE '85岁以上' END AS age_group " +
            "FROM elder WHERE (#{community} IS NULL OR #{community} = '' OR community_id = #{community})) t " +
            "GROUP BY t.age_group ORDER BY MIN(t.age)")
    List<Map<String, Object>> selectAgeProfile(@Param("community") String community);

    /** 社区健康对比 */
    @Select("SELECT c.name AS name, COUNT(e.id) AS elders, " +
            "ROUND(AVG(e.abnormal_flag) * 100, 1) AS abnormalRate, " +
            "ROUND(AVG(e.sbp), 0) AS avgSbp, ROUND(AVG(e.glu), 1) AS avgGlu, " +
            "SUM(CASE WHEN e.risk_level = '极高风险' THEN 1 ELSE 0 END) AS highRisk, " +
            "ROUND(SUM(e.monitored) / COUNT(e.id) * 100, 1) AS coverage " +
            "FROM community c LEFT JOIN elder e ON e.community_id = c.id " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR c.id = #{community}) " +
            "GROUP BY c.id, c.name ORDER BY c.id")
    List<Map<String, Object>> selectCommunityCompare(@Param("community") String community);

    /** 风险等级分布（带字典配色与分值区间） */
    @Select("SELECT e.risk_level AS name, d.color AS color, d.extra AS `range`, COUNT(*) AS `count`, d.sort AS sort " +
            "FROM elder e LEFT JOIN sys_dict d ON d.dict_type = 'risk_level' AND d.name = e.risk_level " +
            "WHERE (#{community} IS NULL OR #{community} = '' OR e.community_id = #{community}) " +
            "GROUP BY e.risk_level, d.color, d.extra, d.sort ORDER BY d.sort")
    List<Map<String, Object>> selectRiskLevels(@Param("community") String community);

    /** 高危关注名单 */
    @Select("SELECT e.id AS id, e.name AS name, e.age AS age, c.name AS community, e.risk_score AS score, " +
            "GROUP_CONCAT(DISTINCT ec.chronic_name) AS tags, DATE_FORMAT(e.last_check, '%Y-%m-%d') AS lastCheck " +
            "FROM elder e JOIN community c ON c.id = e.community_id " +
            "LEFT JOIN elder_chronic ec ON ec.elder_id = e.id " +
            "WHERE e.risk_level IN ('高风险', '极高风险') AND " +
            "(#{community} IS NULL OR #{community} = '' OR e.community_id = #{community}) " +
            "GROUP BY e.id, e.name, e.age, c.name, e.risk_score, e.last_check " +
            "ORDER BY e.risk_score DESC, e.age DESC LIMIT #{limit}")
    List<Map<String, Object>> selectWatchList(@Param("limit") int limit, @Param("community") String community);

    /** 高危老人数 */
    @Select("SELECT COUNT(*) FROM elder WHERE risk_level IN ('高风险', '极高风险') AND " +
            "(#{community} IS NULL OR #{community} = '' OR community_id = #{community})")
    Integer selectHighRiskCount(@Param("community") String community);

    /** 老人档案列表（慢病标签聚合成字符串，Service 层再拆成数组） */
    @Select("<script>" +
            "SELECT e.id, e.name, e.gender, e.age, c.name AS community, e.address, e.living, " +
            "GROUP_CONCAT(DISTINCT ec.chronic_name) AS tags, e.score, e.sbp, e.glu, e.hr, e.spo2, " +
            "e.device_bound AS device, DATE_FORMAT(e.last_check, '%Y-%m-%d') AS lastCheck " +
            "FROM elder e JOIN community c ON c.id = e.community_id " +
            "LEFT JOIN elder_chronic ec ON ec.elder_id = e.id " +
            "<where>" +
            "  <if test='community != null and community != \"\"'> AND c.id = #{community} </if>" +
            "  <if test='keyword != null and keyword != \"\"'> AND e.name LIKE CONCAT('%', #{keyword}, '%') </if>" +
            "</where>" +
            "GROUP BY e.id, e.name, e.gender, e.age, c.name, e.address, e.living, e.score, " +
            "e.sbp, e.glu, e.hr, e.spo2, e.device_bound, e.last_check " +
            "ORDER BY e.id LIMIT #{size}" +
            "</script>")
    List<Map<String, Object>> selectElderList(@Param("community") String community,
                                              @Param("keyword") String keyword,
                                              @Param("size") int size);

    /** 老人总数 */
    @Select("SELECT COUNT(*) FROM elder")
    Integer selectTotal();

    /** 全量档案页统计，列表 size 变化不影响卡片口径 */
    @Select("<script>SELECT COUNT(*) AS total, " +
            "SUM(CASE WHEN e.living = '独居' THEN 1 ELSE 0 END) AS alone, " +
            "SUM(CASE WHEN e.device_bound = '已绑定' THEN 1 ELSE 0 END) AS deviceBound, " +
            "SUM(CASE WHEN COALESCE(ec.chronic_count, 0) &gt;= 2 THEN 1 ELSE 0 END) AS multiChronic " +
            "FROM elder e LEFT JOIN (SELECT elder_id, COUNT(DISTINCT chronic_name) AS chronic_count " +
            "FROM elder_chronic GROUP BY elder_id) ec ON ec.elder_id = e.id " +
            "<where><if test='community != null and community != \"\"'> " +
            "e.community_id = #{community} " +
            "</if></where></script>")
    Map<String, Object> selectArchiveStats(@Param("community") String community);

    @Select("<script>SELECT COUNT(DISTINCT e.id) FROM elder e JOIN community c ON c.id=e.community_id " +
            "<where><if test='community != null and community != \"\"'>AND c.id=#{community}</if> " +
            "<if test='keyword != null and keyword != \"\"'>AND e.name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "</where></script>")
    Integer selectElderCount(@Param("community") String community, @Param("keyword") String keyword);
}
