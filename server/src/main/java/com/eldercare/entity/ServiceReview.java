package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 服务评价 */
@Data
@TableName("service_review")
public class ServiceReview {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderId;
    private String elderId;
    private String communityId;
    private Integer rating;
    private BigDecimal dimTimely;
    private BigDecimal dimProfession;
    private BigDecimal dimAttitude;
    private BigDecimal dimMatch;
    private BigDecimal dimPrivacy;
    private BigDecimal dimFamily;
    private String content;
    private LocalDateTime createTime;
}
