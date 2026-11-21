package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 健康指标日统计（预聚合） */
@Data
@TableName("health_daily_stat")
public class HealthDailyStat {

    @TableId(type = IdType.AUTO)
    private Long id;
    private LocalDate statDate;
    private String communityId;
    private String indicatorKey;
    private Integer sampleCnt;
    private Integer abnormalCnt;
    private BigDecimal avgValue;
}
