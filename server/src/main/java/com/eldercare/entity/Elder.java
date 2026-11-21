package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 老人健康档案 */
@Data
@TableName("elder")
public class Elder {

    @TableId(type = IdType.INPUT)
    private String id;
    private String name;
    private String gender;
    private Integer age;
    private String communityId;
    private String address;
    private String living;
    private BigDecimal score;
    private Integer riskScore;
    private String riskLevel;
    private Integer sbp;
    private Integer dbp;
    private BigDecimal glu;
    private Integer hr;
    private Integer spo2;
    private BigDecimal bmi;
    private Integer sbpAbn;
    private Integer dbpAbn;
    private Integer gluAbn;
    private Integer hrAbn;
    private Integer spo2Abn;
    private Integer bmiAbn;
    private Integer abnormalFlag;
    private Integer archived;
    private Integer monitored;
    private String deviceBound;
    private LocalDate lastCheck;
    private LocalDateTime createTime;
}
