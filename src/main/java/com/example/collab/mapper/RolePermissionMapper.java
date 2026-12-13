package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.RolePermissionEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import java.util.Collection;

@Mapper
public interface RolePermissionMapper extends BaseMapper<RolePermissionEntity> {

    @Insert({"<script>", "INSERT INTO role_permission (role_id, perm_id, deleted) VALUES",
            "<foreach collection='permIds' item='permId' separator=','>",
            "(#{roleId}, #{permId}, 0)", "</foreach>", "</script>"})
    int insertPermissions(@Param("roleId") Long roleId, @Param("permIds") Collection<Long> permIds);

    @Delete("DELETE FROM role_permission WHERE role_id = #{roleId}")
    int physicallyDeleteByRoleId(@Param("roleId") Long roleId);
}
