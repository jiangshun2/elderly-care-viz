package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 紧急事件台账（五个阶段时间戳支撑漏斗） */
@Data
@TableName("emergency_event")
public class EmergencyEvent {

    @TableId(type = IdType.INPUT)
    private String id;
    private String typeName;
    private String levelName;
    private String communityId;
    private String elderId;
    private String device;
    private String triggerType;
    private String staffId;
    private LocalDateTime reportTime;
    private LocalDateTime acceptTime;
    private LocalDateTime dispatchTime;
    private LocalDateTime arriveTime;
    private LocalDateTime finishTime;
    private BigDecimal responseTime;
    private BigDecimal handleTime;
    private String status;
    private String result;
}
