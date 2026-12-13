package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.RolePermissionEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RolePermissionMapper extends BaseMapper<RolePermissionEntity> {

    @Delete("DELETE FROM role_permission WHERE role_id = #{roleId}")
    int physicallyDeleteByRoleId(@Param("roleId") Long roleId);
}
