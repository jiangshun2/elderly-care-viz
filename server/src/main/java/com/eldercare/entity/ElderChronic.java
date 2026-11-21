package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 老人慢病标签 */
@Data
@TableName("elder_chronic")
public class ElderChronic {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String elderId;
    private String chronicName;
}
