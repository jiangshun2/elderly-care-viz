package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 关键操作审计日志（只追加，不修改） */
@Data
@TableName("audit_log")
public class AuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String userId;
    private String username;
    private String displayName;
    private String roleKey;
    private String action;
    private String module;
    private String targetType;
    private String targetId;
    private String communityId;
    private String detail;
    private String ip;
    private String userAgent;
    private LocalDateTime createTime;
}
