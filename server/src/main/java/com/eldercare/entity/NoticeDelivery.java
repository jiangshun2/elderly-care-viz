package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 升级通知的送达与确认记录 */
@Data
@TableName("notice_delivery")
public class NoticeDelivery {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String bizType;
    private String bizId;
    private String communityId;
    private String channel;
    private String targetRole;
    private String targetUserId;
    private String targetName;
    private String sentBy;
    private String sentByName;
    private LocalDateTime sentAt;
    private LocalDateTime acknowledgedAt;
    private String acknowledgedBy;
    private String note;
}
