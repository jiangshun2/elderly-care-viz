package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.SysDict;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface SysDictMapper extends BaseMapper<SysDict> {

    /** 按类型取字典（有序） */
    @Select("SELECT code, name, color, extra FROM sys_dict WHERE dict_type = #{type} ORDER BY sort")
    List<Map<String, Object>> selectByType(@Param("type") String type);
}
