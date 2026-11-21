package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/** 人员技能评分 */
@Data
@TableName("staff_skill")
public class StaffSkill {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String staffId;
    private String roleName;
    private String indicator;
    private BigDecimal score;
}
