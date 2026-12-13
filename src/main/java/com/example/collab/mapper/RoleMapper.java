package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.RoleEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RoleMapper extends BaseMapper<RoleEntity> {

    @Select("SELECT * FROM `role` WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    RoleEntity lockById(@Param("id") Long id);

    @Select("SELECT * FROM `role` WHERE role_code = #{roleCode} AND deleted = 0 LIMIT 1")
    RoleEntity selectActiveByCode(@Param("roleCode") String roleCode);

    @Select("SELECT * FROM `role` WHERE role_code = #{roleCode} LIMIT 1")
    RoleEntity selectIncludingDeletedByCode(@Param("roleCode") String roleCode);
}
