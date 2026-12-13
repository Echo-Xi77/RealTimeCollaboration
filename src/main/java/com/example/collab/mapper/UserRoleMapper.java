package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.UserRoleEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UserRoleMapper extends BaseMapper<UserRoleEntity> {

    @Select("SELECT r.role_code FROM user_role ur "
            + "JOIN `role` r ON r.id = ur.role_id AND r.deleted = 0 "
            + "WHERE ur.user_id = #{userId} AND ur.deleted = 0 ORDER BY r.role_code")
    List<String> selectRoleCodes(@Param("userId") Long userId);

    @Select("SELECT * FROM user_role WHERE user_id = #{userId} AND role_id = #{roleId} LIMIT 1")
    UserRoleEntity selectIncludingDeleted(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Update("UPDATE user_role SET deleted = 0, update_time = CURRENT_TIMESTAMP "
            + "WHERE user_id = #{userId} AND role_id = #{roleId}")
    int restore(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
