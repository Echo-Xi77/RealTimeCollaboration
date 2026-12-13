package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.TeamEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TeamMapper extends BaseMapper<TeamEntity> {

    @Select("SELECT * FROM team WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    TeamEntity lockById(@Param("id") Long id);
}
