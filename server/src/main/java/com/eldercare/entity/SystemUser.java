package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SystemUser {
    @TableId
    private String id;
    private String username;
    private String displayName;
    private String passwordHash;
    private String roleKey;
    private String staffId;
    /** 审核通过后绑定的养老机构账号 */
    private String institutionId;
    /** Comma-separated community IDs, or * for organization-wide scope. */
    private String communityScope;
    private Boolean enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
