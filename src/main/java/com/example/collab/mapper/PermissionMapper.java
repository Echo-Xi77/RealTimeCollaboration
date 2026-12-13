package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.PermissionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PermissionMapper extends BaseMapper<PermissionEntity> {

    @Select("SELECT p.perm_code FROM user_role ur "
            + "JOIN role_permission rp ON rp.role_id = ur.role_id AND rp.deleted = 0 "
            + "JOIN `permission` p ON p.id = rp.perm_id AND p.deleted = 0 "
            + "JOIN `role` r ON r.id = ur.role_id AND r.deleted = 0 "
            + "WHERE ur.user_id = #{userId} AND ur.deleted = 0 "
            + "ORDER BY p.perm_code")
    List<String> selectCodesByUserId(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) > 0 FROM user_role ur "
            + "JOIN role_permission rp ON rp.role_id = ur.role_id AND rp.deleted = 0 "
            + "JOIN `permission` p ON p.id = rp.perm_id AND p.deleted = 0 "
            + "JOIN `role` r ON r.id = ur.role_id AND r.deleted = 0 "
            + "WHERE ur.user_id = #{userId} AND ur.deleted = 0 AND p.perm_code = #{permCode}")
    boolean hasPermission(@Param("userId") Long userId, @Param("permCode") String permCode);

    @Select("SELECT p.perm_code FROM role_permission rp "
            + "JOIN `permission` p ON p.id = rp.perm_id AND p.deleted = 0 "
            + "WHERE rp.role_id = #{roleId} AND rp.deleted = 0 ORDER BY p.perm_code")
    List<String> selectCodesByRoleId(@Param("roleId") Long roleId);
}
