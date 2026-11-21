package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.Notice;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface NoticeMapper extends BaseMapper<Notice> {

    /** 最新通知（按时间倒序） */
    @Select("SELECT id, level, title, create_time AS createTime FROM notice " +
            "ORDER BY create_time DESC LIMIT #{limit}")
    List<Map<String, Object>> selectLatest(@Param("limit") int limit);
}
