package com.eldercare.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ExportRequestMapper {

    @Insert("INSERT INTO export_request (id, requester_id, requester_name, role_key, type, community_id, days, fields, reason, status, created_at) " +
            "VALUES (#{id}, #{requesterId}, #{requesterName}, #{roleKey}, #{type}, #{communityId}, #{days}, #{fields}, #{reason}, 'pending', NOW())")
    int insert(@Param("id") String id, @Param("requesterId") String requesterId, @Param("requesterName") String requesterName,
                @Param("roleKey") String roleKey, @Param("type") String type, @Param("communityId") String communityId,
                @Param("days") int days, @Param("fields") String fields, @Param("reason") String reason);

    @Select("<script>SELECT id, requester_name AS requesterName, type, community_id AS communityId, days, fields, reason, status, " +
            "review_note AS reviewNote, reviewer_name AS reviewerName, rows_count AS rowsCount, token, " +
            "DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createdAt, " +
            "DATE_FORMAT(reviewed_at,'%Y-%m-%d %H:%i') AS reviewedAt, " +
            "CASE WHEN token IS NOT NULL AND expires_at > NOW() AND downloaded_at IS NULL THEN 1 ELSE 0 END AS downloadable " +
            "FROM export_request " +
            "<where>" +
            "<if test='requesterId != null and requesterId != \"\"'> AND requester_id = #{requesterId}</if>" +
            "<if test='status != null and status != \"\"'> AND status = #{status}</if>" +
            "</where> ORDER BY created_at DESC LIMIT #{size}</script>")
    List<Map<String, Object>> selectList(@Param("requesterId") String requesterId,
                                         @Param("status") String status,
                                         @Param("size") int size);

    @Select("SELECT id, requester_id AS requesterId, requester_name AS requesterName, role_key AS roleKey, type, " +
            "community_id AS communityId, days, fields, reason, status, reviewer_id AS reviewerId, " +
            "review_note AS reviewNote, token, expires_at AS expiresAt, content, rows_count AS rowsCount, " +
            "downloaded_at AS downloadedAt FROM export_request WHERE id = #{id}")
    Map<String, Object> selectById(@Param("id") String id);

    @Select("SELECT id FROM export_request WHERE token = #{token} AND status = 'approved' " +
            "AND expires_at > NOW() AND downloaded_at IS NULL")
    String selectIdByToken(@Param("token") String token);

    @Update("UPDATE export_request SET status = #{status}, reviewer_id = #{reviewerId}, reviewer_name = #{reviewerName}, " +
            "review_note = #{note}, reviewed_at = NOW(), token = #{token}, expires_at = #{expiresAt}, content = #{content}, " +
            "rows_count = #{rowsCount} WHERE id = #{id} AND status = 'pending'")
    int review(@Param("id") String id, @Param("status") String status, @Param("reviewerId") String reviewerId,
               @Param("reviewerName") String reviewerName, @Param("note") String note, @Param("token") String token,
               @Param("expiresAt") LocalDateTime expiresAt, @Param("content") String content, @Param("rowsCount") int rowsCount);

    @Update("UPDATE export_request SET downloaded_at = NOW() WHERE id = #{id} AND downloaded_at IS NULL")
    int markDownloaded(@Param("id") String id);

    @Update("UPDATE export_request SET status = 'expired', token = NULL WHERE status = 'approved' AND expires_at < NOW()")
    int expireOverdue();

    @Select("SELECT COUNT(*) FROM export_request WHERE status = 'pending'")
    int countPending();
}
