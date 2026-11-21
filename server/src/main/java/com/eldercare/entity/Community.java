package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 社区基础档案 */
@Data
@TableName("community")
public class Community {

    @TableId(type = IdType.INPUT)
    private String id;
    private String name;
    private Integer elders;
    private Integer serviceRadius;
    private LocalDateTime createTime;
}
