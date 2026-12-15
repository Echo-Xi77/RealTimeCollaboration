package com.example.collab.mapper;

import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.collab.entity.TaskEntity;
import com.example.collab.vo.MyTaskVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TaskMapper extends BaseMapper<TaskEntity> {

    @Select("SELECT * FROM task WHERE id = #{taskId} AND deleted = 0 FOR UPDATE")
    TaskEntity lockById(@Param("taskId") Long taskId);

    @Select("SELECT p.team_id FROM task t JOIN project p ON p.id = t.project_id WHERE t.id = #{taskId}")
    Long teamIdForTask(@Param("taskId") Long taskId);

    /**
     * 指派给我的任务（跨项目）。只包含进行中项目、且我仍是所在团队成员的任务。
     * 排序：未完成在前，其次按截止时间升序（无截止时间在后），最后按 ID 倒序。
     */
    @Select("""
            <script>
            SELECT t.id, t.project_id AS projectId, t.title, t.description,
                   t.assignee_id AS assigneeId, t.creator_id AS creatorId, t.status, t.priority,
                   t.due_time AS dueTime, t.done_time AS doneTime,
                   p.project_name AS projectName, p.team_id AS teamId, tm.team_name AS teamName
            FROM task t
            JOIN project p ON p.id = t.project_id AND p.deleted = 0 AND p.status = 1
            JOIN team tm ON tm.id = p.team_id AND tm.deleted = 0
            JOIN team_member m ON m.team_id = p.team_id AND m.user_id = #{userId} AND m.deleted = 0
            WHERE t.assignee_id = #{userId} AND t.deleted = 0
            <if test="status != null">AND t.status = #{status}</if>
            ORDER BY (t.status = 'DONE'), (t.due_time IS NULL), t.due_time, t.id DESC
            </script>
            """)
    IPage<MyTaskVO> selectMine(Page<MyTaskVO> page, @Param("userId") Long userId, @Param("status") String status);

    @Select("SELECT COUNT(*) FROM task WHERE project_id = #{projectId} AND deleted = 0")
    long countByProjectId(@Param("projectId") Long projectId);

    @Select("SELECT COUNT(*) FROM task WHERE project_id = #{projectId} AND status = 'DONE' AND deleted = 0")
    long countDoneByProjectId(@Param("projectId") Long projectId);
}
