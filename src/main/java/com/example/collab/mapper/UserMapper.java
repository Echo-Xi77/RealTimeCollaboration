package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {

    @Select("SELECT * FROM `user` WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    UserEntity lockById(@Param("id") Long id);

    @Select("SELECT * FROM `user` WHERE id = #{id} AND deleted = 0 AND status = 1 LIMIT 1")
    UserEntity selectActiveById(@Param("id") Long id);

    @Select("SELECT * FROM `user` WHERE username = #{username} LIMIT 1")
    UserEntity selectIncludingDeletedByUsername(@Param("username") String username);
}
