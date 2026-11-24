package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 邮箱注册验证码与发送频控，每个邮箱仅保留一条记录。 */
@Data
@TableName("sys_email_verification")
public class EmailVerification {
    @TableId
    private String email;
    private String codeHash;
    private String salt;
    private LocalDateTime expiresAt;
    private LocalDateTime lastSentAt;
    private LocalDate sendDate;
    private Integer sendCountToday;
    private Integer failCount;
    private LocalDateTime usedAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
