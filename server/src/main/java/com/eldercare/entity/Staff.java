package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/** 服务人员档案 */
@Data
@TableName("staff")
public class Staff {

    @TableId(type = IdType.INPUT)
    private String id;
    private String name;
    private String roleName;
    private String communityId;
    private Integer age;
    private String phone;
    private Integer totalOrders;
    private BigDecimal avgResponse;
    private BigDecimal satisfaction;
    private String status;
    private Integer onDuty;
}
