package com.example.collab.event;

import com.example.collab.entity.FocusRecordEntity;
import com.example.collab.entity.TaskEntity;
import com.example.collab.mapper.FocusRecordMapper;
import com.example.collab.mapper.StatDailyMapper;
import com.example.collab.mapper.TaskMapper;
import org.springframework.stereotype.Service;

@Service
public class EventAggregationService {

    private final TaskMapper tasks;
    private final FocusRecordMapper focusRecords;
    private final StatDailyMapper stats;

    public EventAggregationService(TaskMapper tasks, FocusRecordMapper focusRecords, StatDailyMapper stats) {
        this.tasks = tasks;
        this.focusRecords = focusRecords;
        this.stats = stats;
    }

    public void aggregate(CollabEvent event) {
        if (event.teamId() == null) {
            return;
        }
        switch (event.eventType()) {
            case "TASK_CREATED" -> {
                TaskEntity task = tasks.selectById(event.refId());
                if (task != null) {
                    stats.refresh(event.teamId(), task.getCreatorId(), task.getCreateTime().toLocalDate());
                }
            }
            case "TASK_STATUS_CHANGED", "TASK_ASSIGNED" -> {
                TaskEntity task = tasks.selectById(event.refId());
                if (task != null && "DONE".equals(task.getStatus()) && task.getDoneTime() != null) {
                    stats.refreshDoneAssignees(event.teamId(), task.getDoneTime().toLocalDate());
                    stats.refresh(event.teamId(), task.getAssigneeId(), task.getDoneTime().toLocalDate());
                }
            }
            case "FOCUS_ENDED" -> {
                FocusRecordEntity focus = focusRecords.selectById(event.refId());
                if (focus != null && focus.getEndTime() != null) {
                    stats.refresh(event.teamId(), focus.getUserId(), focus.getEndTime().toLocalDate());
                }
            }
            default -> { }
        }
    }
}
