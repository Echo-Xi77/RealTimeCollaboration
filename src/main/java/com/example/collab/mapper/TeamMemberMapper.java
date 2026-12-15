package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.TeamMemberEntity;
import com.example.collab.vo.TeamMemberVO;
import com.example.collab.vo.TeamSummaryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface TeamMemberMapper extends BaseMapper<TeamMemberEntity> {

    @Select("SELECT * FROM team_member WHERE team_id = #{teamId} AND user_id = #{userId} LIMIT 1")
    TeamMemberEntity selectIncludingDeleted(@Param("teamId") Long teamId,
                                            @Param("userId") Long userId);

    @Update("UPDATE team_member SET level = #{level}, join_time = CURRENT_TIMESTAMP, deleted = 0, "
            + "update_time = CURRENT_TIMESTAMP WHERE team_id = #{teamId} AND user_id = #{userId}")
    int restore(@Param("teamId") Long teamId, @Param("userId") Long userId,
                @Param("level") String level);

    @Select("SELECT t.id, t.team_name AS teamName, t.owner_id AS ownerId, tm.level, "
            + "CASE WHEN tm.level = 'OWNER' THEN t.invite_code ELSE NULL END AS inviteCode "
            + "FROM team_member tm JOIN team t ON t.id = tm.team_id AND t.deleted = 0 "
            + "WHERE tm.user_id = #{userId} AND tm.deleted = 0 ORDER BY t.id DESC")
    List<TeamSummaryVO> selectTeamsForUser(@Param("userId") Long userId);

    @Select("SELECT tm.user_id AS userId, u.username, u.nickname, tm.level, tm.join_time AS joinTime "
            + "FROM team_member tm JOIN `user` u ON u.id = tm.user_id AND u.deleted = 0 "
            + "WHERE tm.team_id = #{teamId} AND tm.deleted = 0 ORDER BY tm.level, tm.join_time")
    List<TeamMemberVO> selectMembers(@Param("teamId") Long teamId);
}
