package com.eldercare.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.entity.Community;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface CommunityMapper extends BaseMapper<Community> {

    /** 平均服务半径（米） */
    @Select("SELECT ROUND(AVG(service_radius), 0) AS avgRadius FROM community WHERE (#{community} IS NULL OR #{community} = '' OR id = #{community})")
    Integer selectAvgRadius(@Param("community") String community);

    /** 社区基础列表（登录授权与人员分布仅需要编号和名称） */
    @Select("SELECT c.id, c.name FROM community c ORDER BY c.id")
    List<Map<String, Object>> selectBaseList();
}
