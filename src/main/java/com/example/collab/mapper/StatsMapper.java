package com.example.collab.mapper;

import com.example.collab.vo.LeaderboardVO;
import com.example.collab.vo.TeamStatsVO.DailyTrendVO;
import com.example.collab.vo.TeamStatsVO.MemberTaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDate;
import java.util.List;

@Mapper
public interface StatsMapper {

    @Select("SELECT stat_date AS date, SUM(task_done) AS taskDone FROM stat_daily "
            + "WHERE team_id = #{teamId} AND deleted = 0 AND stat_date BETWEEN #{from} AND #{to} "
            + "GROUP BY stat_date ORDER BY stat_date")
    List<DailyTrendVO> trend(@Param("teamId") Long teamId, @Param("from") LocalDate from,
                            @Param("to") LocalDate to);

    @Select("""
            SELECT tm.user_id AS userId, u.nickname,
              COUNT(t.id) AS total, COALESCE(SUM(t.status = 'DONE'), 0) AS done
            FROM team_member tm JOIN `user` u ON u.id = tm.user_id AND u.deleted = 0
            LEFT JOIN project p ON p.team_id = tm.team_id AND p.deleted = 0 AND p.status = 1
            LEFT JOIN task t ON t.project_id = p.id AND t.assignee_id = tm.user_id AND t.deleted = 0
            WHERE tm.team_id = #{teamId} AND tm.deleted = 0
            GROUP BY tm.user_id, u.nickname ORDER BY tm.user_id
            """)
    List<MemberTaskVO> distribution(@Param("teamId") Long teamId);

    @Select("""
            SELECT f.user_id AS userId, u.nickname, COALESCE(SUM(f.duration_sec), 0) AS focusSec
            FROM focus_record f JOIN task t ON t.id = f.task_id
            JOIN `user` u ON u.id = f.user_id AND u.deleted = 0
            WHERE t.project_id = #{projectId} AND f.deleted = 0 AND f.end_time IS NOT NULL
            GROUP BY f.user_id, u.nickname ORDER BY focusSec DESC, f.user_id
            """)
    List<LeaderboardVO> leaderboard(@Param("projectId") Long projectId);

    @Select("""
            SELECT COUNT(*) FROM task t JOIN project p ON p.id = t.project_id
            WHERE p.team_id = #{teamId} AND p.deleted = 0 AND p.status = 1 AND t.deleted = 0
            """)
    long total(@Param("teamId") Long teamId);

    @Select("""
            SELECT COUNT(*) FROM task t JOIN project p ON p.id = t.project_id
            WHERE p.team_id = #{teamId} AND p.deleted = 0 AND p.status = 1 AND t.deleted = 0 AND t.status = 'DONE'
            """)
    long done(@Param("teamId") Long teamId);

    @Select("""
            SELECT COUNT(*) FROM task t JOIN project p ON p.id = t.project_id
            WHERE p.team_id = #{teamId} AND p.deleted = 0 AND p.status = 1 AND t.deleted = 0
              AND t.status <> 'DONE' AND t.due_time < CURRENT_TIMESTAMP
            """)
    long overdue(@Param("teamId") Long teamId);
}
