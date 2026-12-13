package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.StatDailyEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import java.time.LocalDate;

@Mapper
public interface StatDailyMapper extends BaseMapper<StatDailyEntity> {

    @Update("""
            UPDATE stat_daily s SET s.task_done = (
              SELECT COUNT(*) FROM task t JOIN project p ON p.id = t.project_id
              WHERE p.team_id = s.team_id AND t.assignee_id = s.user_id AND t.deleted = 0
                AND t.status = 'DONE' AND t.done_time >= #{date}
                AND t.done_time < DATE_ADD(#{date}, INTERVAL 1 DAY)),
              s.update_time = CURRENT_TIMESTAMP
            WHERE s.team_id = #{teamId} AND s.stat_date = #{date} AND s.deleted = 0
            """)
    int refreshDoneAssignees(@Param("teamId") Long teamId, @Param("date") LocalDate date);

    @Insert("""
            INSERT INTO stat_daily (team_id, user_id, stat_date, task_done, task_created, focus_sec)
            SELECT #{teamId}, #{userId}, #{date},
              (SELECT COUNT(*) FROM task t JOIN project p ON p.id = t.project_id
               WHERE p.team_id = #{teamId} AND t.assignee_id = #{userId} AND t.deleted = 0
                 AND t.status = 'DONE' AND t.done_time >= #{date} AND t.done_time < DATE_ADD(#{date}, INTERVAL 1 DAY)),
              (SELECT COUNT(*) FROM task t JOIN project p ON p.id = t.project_id
               WHERE p.team_id = #{teamId} AND t.creator_id = #{userId} AND t.deleted = 0
                 AND t.create_time >= #{date} AND t.create_time < DATE_ADD(#{date}, INTERVAL 1 DAY)),
              (SELECT COALESCE(SUM(f.duration_sec), 0) FROM focus_record f
               JOIN task t ON t.id = f.task_id JOIN project p ON p.id = t.project_id
               WHERE p.team_id = #{teamId} AND f.user_id = #{userId} AND f.deleted = 0
                 AND f.end_time >= #{date} AND f.end_time < DATE_ADD(#{date}, INTERVAL 1 DAY))
            ON DUPLICATE KEY UPDATE task_done = VALUES(task_done), task_created = VALUES(task_created),
              focus_sec = VALUES(focus_sec), deleted = 0, update_time = CURRENT_TIMESTAMP
            """)
    int refresh(@Param("teamId") Long teamId, @Param("userId") Long userId, @Param("date") LocalDate date);
}
