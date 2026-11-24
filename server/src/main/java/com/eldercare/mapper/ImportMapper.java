package com.eldercare.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * CSV 导入读写：外键校验查询 + 目标表写入。
 * 所有写操作参与 ImportService 的事务，数据库异常由外层整批回滚。
 */
public interface ImportMapper {

    /* ---------------- 校验查询 ---------------- */

    @Select("SELECT id, community_id AS communityId, last_check AS lastCheck FROM elder WHERE id = #{id}")
    Map<String, Object> selectElder(@Param("id") String id);

    @Select("SELECT name FROM community WHERE id = #{id}")
    String selectCommunityName(@Param("id") String id);

    @Select("SELECT name FROM sys_dict WHERE dict_type = 'staff_role' ORDER BY sort")
    List<String> selectStaffRoles();

    @Select("SELECT id, name, role_name AS roleName, community_id AS communityId, age, phone, " +
            "total_orders AS totalOrders, avg_response AS avgResponse, satisfaction, status " +
            "FROM staff WHERE id = #{id}")
    Map<String, Object> selectStaff(@Param("id") String id);

    @Select("SELECT COUNT(*) FROM vital_sign WHERE elder_id = #{elderId} AND check_time = #{checkTime}")
    int countVital(@Param("elderId") String elderId, @Param("checkTime") LocalDateTime checkTime);

    @Select("SELECT COUNT(*) FROM elder_chronic WHERE elder_id = #{elderId} AND chronic_name = #{name}")
    int countChronic(@Param("elderId") String elderId, @Param("name") String name);

    @Select("SELECT id FROM staff_skill WHERE staff_id = #{staffId} AND indicator = #{indicator} LIMIT 1")
    Long selectSkillId(@Param("staffId") String staffId, @Param("indicator") String indicator);

    /* ---------------- 体征 ---------------- */

    @Insert("INSERT INTO vital_sign(elder_id, community_id, check_time, sbp, dbp, glu, hr, spo2, bmi, abnormal_flag, device) " +
            "VALUES(#{elderId}, #{communityId}, #{checkTime}, #{sbp}, #{dbp}, #{glu}, #{hr}, #{spo2}, #{bmi}, #{abnormalFlag}, #{device})")
    int insertVital(@Param("elderId") String elderId,
                    @Param("communityId") String communityId,
                    @Param("checkTime") LocalDateTime checkTime,
                    @Param("sbp") int sbp,
                    @Param("dbp") int dbp,
                    @Param("glu") BigDecimal glu,
                    @Param("hr") int hr,
                    @Param("spo2") int spo2,
                    @Param("bmi") BigDecimal bmi,
                    @Param("abnormalFlag") int abnormalFlag,
                    @Param("device") String device);

    @Select("SELECT elder_id AS elderId, community_id AS communityId, check_time AS checkTime, " +
            "sbp, dbp, glu, hr, spo2, bmi FROM vital_sign WHERE elder_id = #{elderId} " +
            "ORDER BY check_time DESC, id DESC LIMIT 1")
    Map<String, Object> selectLatestVital(@Param("elderId") String elderId);

    @Update("UPDATE elder SET sbp = #{sbp}, dbp = #{dbp}, glu = #{glu}, hr = #{hr}, spo2 = #{spo2}, bmi = #{bmi}, " +
            "sbp_abn = #{sbpAbn}, dbp_abn = #{dbpAbn}, glu_abn = #{gluAbn}, hr_abn = #{hrAbn}, " +
            "spo2_abn = #{spo2Abn}, bmi_abn = #{bmiAbn}, abnormal_flag = #{abnormalFlag}, last_check = #{lastCheck} " +
            "WHERE id = #{id}")
    int updateElderSnapshot(@Param("id") String id,
                            @Param("sbp") int sbp,
                            @Param("dbp") int dbp,
                            @Param("glu") BigDecimal glu,
                            @Param("hr") int hr,
                            @Param("spo2") int spo2,
                            @Param("bmi") BigDecimal bmi,
                            @Param("sbpAbn") int sbpAbn,
                            @Param("dbpAbn") int dbpAbn,
                            @Param("gluAbn") int gluAbn,
                            @Param("hrAbn") int hrAbn,
                            @Param("spo2Abn") int spo2Abn,
                            @Param("bmiAbn") int bmiAbn,
                            @Param("abnormalFlag") int abnormalFlag,
                            @Param("lastCheck") LocalDate lastCheck);

    @Insert("INSERT INTO vital_abnormal(elder_id, community_id, check_time, indicator, indicator_key, value, level_name, device) " +
            "VALUES(#{elderId}, #{communityId}, #{checkTime}, #{indicator}, #{indicatorKey}, #{value}, #{levelName}, #{device})")
    int insertAbnormal(@Param("elderId") String elderId,
                       @Param("communityId") String communityId,
                       @Param("checkTime") LocalDateTime checkTime,
                       @Param("indicator") String indicator,
                       @Param("indicatorKey") String indicatorKey,
                       @Param("value") BigDecimal value,
                       @Param("levelName") String levelName,
                       @Param("device") String device);

    /* ---------------- 日统计 ---------------- */

    @Select("SELECT sbp, dbp, glu, hr, spo2, bmi FROM vital_sign WHERE community_id = #{communityId} " +
            "AND check_time >= #{start} AND check_time < #{end}")
    List<Map<String, Object>> selectVitalByDay(@Param("communityId") String communityId,
                                               @Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);

    @Insert("INSERT INTO health_daily_stat(stat_date, community_id, indicator_key, sample_cnt, abnormal_cnt, avg_value) " +
            "VALUES(#{statDate}, #{communityId}, #{indicatorKey}, #{sampleCnt}, #{abnormalCnt}, #{avgValue}) " +
            "ON DUPLICATE KEY UPDATE sample_cnt = VALUES(sample_cnt), abnormal_cnt = VALUES(abnormal_cnt), avg_value = VALUES(avg_value)")
    int upsertDailyStat(@Param("statDate") LocalDate statDate,
                        @Param("communityId") String communityId,
                        @Param("indicatorKey") String indicatorKey,
                        @Param("sampleCnt") int sampleCnt,
                        @Param("abnormalCnt") int abnormalCnt,
                        @Param("avgValue") BigDecimal avgValue);

    /* ---------------- 慢病 ---------------- */

    @Insert("INSERT INTO elder_chronic(elder_id, chronic_name) VALUES(#{elderId}, #{name})")
    int insertChronic(@Param("elderId") String elderId, @Param("name") String name);

    /* ---------------- 人员 ---------------- */

    @Insert("INSERT INTO staff(id, name, role_name, community_id, age, phone, total_orders, avg_response, satisfaction, status, on_duty) " +
            "VALUES(#{id}, #{name}, #{roleName}, #{communityId}, #{age}, #{phone}, #{totalOrders}, #{avgResponse}, #{satisfaction}, #{status}, #{onDuty}) " +
            "ON DUPLICATE KEY UPDATE name = VALUES(name), role_name = VALUES(role_name), community_id = VALUES(community_id), " +
            "age = VALUES(age), phone = VALUES(phone), total_orders = VALUES(total_orders), avg_response = VALUES(avg_response), " +
            "satisfaction = VALUES(satisfaction), status = VALUES(status), on_duty = VALUES(on_duty)")
    int upsertStaff(@Param("id") String id,
                    @Param("name") String name,
                    @Param("roleName") String roleName,
                    @Param("communityId") String communityId,
                    @Param("age") int age,
                    @Param("phone") String phone,
                    @Param("totalOrders") int totalOrders,
                    @Param("avgResponse") BigDecimal avgResponse,
                    @Param("satisfaction") BigDecimal satisfaction,
                    @Param("status") String status,
                    @Param("onDuty") int onDuty);

    @Update("UPDATE staff_skill SET role_name = #{roleName}, score = #{score} WHERE id = #{id}")
    int updateSkill(@Param("id") long id,
                    @Param("roleName") String roleName,
                    @Param("score") BigDecimal score);

    @Insert("INSERT INTO staff_skill(staff_id, role_name, indicator, score) " +
            "VALUES(#{staffId}, #{roleName}, #{indicator}, #{score})")
    int insertSkill(@Param("staffId") String staffId,
                    @Param("roleName") String roleName,
                    @Param("indicator") String indicator,
                    @Param("score") BigDecimal score);
}
