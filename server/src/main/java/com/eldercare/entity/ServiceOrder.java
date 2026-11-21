package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 服务工单 */
@Data
@TableName("service_order")
public class ServiceOrder {

    @TableId(type = IdType.INPUT)
    private String id;
    private String elderId;
    private String communityId;
    private String serviceType;
    private String staffId;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime finishTime;
    private LocalDateTime serviceStartTime;
    private String serviceNote;
    private String priority;
    private LocalDateTime scheduledTime;
    private String creatorId;
    private String requestKey;
    private Integer duration;
    private BigDecimal waitMinutes;
}
