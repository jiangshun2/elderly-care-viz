package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.ServiceReview;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ServiceReviewMapper extends BaseMapper<ServiceReview> {

    /** 六个满意度维度均分 */
    @Select("SELECT ROUND(AVG(dim_timely), 1) AS timely, ROUND(AVG(dim_profession), 1) AS profession, " +
            "ROUND(AVG(dim_attitude), 1) AS attitude, ROUND(AVG(dim_match), 1) AS matchScore, " +
            "ROUND(AVG(dim_privacy), 1) AS privacy, ROUND(AVG(dim_family), 1) AS family " +
            "FROM service_review r WHERE r.create_time >= DATE_SUB(CURDATE(), INTERVAL 90 DAY) " +
            "AND (#{community} IS NULL OR #{community} = '' OR r.community_id = #{community})")
    Map<String, Object> selectDimensionAvg(@Param("community") String community);

    /** 好评率 */
    @Select("SELECT ROUND(SUM(CASE WHEN rating >= 4 THEN 1 ELSE 0 END) / COUNT(*) * 100, 1) " +
            "FROM service_review r WHERE (#{community} IS NULL OR #{community} = '' OR r.community_id = #{community})")
    Double selectSatisfiedRate(@Param("community") String community);

    /** 评分分布 */
    @Select("SELECT rating AS rating, COUNT(*) AS value FROM service_review r WHERE " +
            "(#{community} IS NULL OR #{community} = '' OR r.community_id = #{community}) GROUP BY rating")
    List<Map<String, Object>> selectRatingDistribution(@Param("community") String community);

    /** 最新评价（姓名脱敏） */
    @Select("SELECT CONCAT(LEFT(e.name, 1), '**') AS user, c.name AS community, r.rating AS rating, " +
            "r.content AS content, DATE_FORMAT(r.create_time, '%Y-%m-%d') AS time " +
            "FROM service_review r JOIN elder e ON e.id = r.elder_id JOIN community c ON c.id = r.community_id " +
            "WHERE r.content IS NOT NULL AND (#{community} IS NULL OR #{community} = '' OR r.community_id = #{community}) " +
            "ORDER BY r.rating DESC, r.create_time DESC LIMIT #{limit}")
    List<Map<String, Object>> selectComments(@Param("limit") int limit, @Param("community") String community);
}
