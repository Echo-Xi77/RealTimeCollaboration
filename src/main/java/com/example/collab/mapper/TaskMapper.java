package com.example.collab.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TaskMapper {

    @Select("SELECT COUNT(*) FROM task WHERE project_id = #{projectId} AND deleted = 0")
    long countByProjectId(@Param("projectId") Long projectId);

    @Select("SELECT COUNT(*) FROM task WHERE project_id = #{projectId} AND status = 'DONE' AND deleted = 0")
    long countDoneByProjectId(@Param("projectId") Long projectId);
}
