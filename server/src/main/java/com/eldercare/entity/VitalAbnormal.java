package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 指标异常明细 */
@Data
@TableName("vital_abnormal")
public class VitalAbnormal {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String elderId;
    private String communityId;
    private LocalDateTime checkTime;
    private String indicator;
    private String indicatorKey;
    private BigDecimal value;
    private String levelName;
    private String device;
}
