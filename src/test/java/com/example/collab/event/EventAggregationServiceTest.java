package com.example.collab.event;

import com.example.collab.entity.FocusRecordEntity;
import com.example.collab.entity.TaskEntity;
import com.example.collab.mapper.FocusRecordMapper;
import com.example.collab.mapper.StatDailyMapper;
import com.example.collab.mapper.TaskMapper;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.mockito.Mockito.*;

class EventAggregationServiceTest {

    private final TaskMapper tasks = mock(TaskMapper.class);
    private final FocusRecordMapper focus = mock(FocusRecordMapper.class);
    private final StatDailyMapper stats = mock(StatDailyMapper.class);
    private final EventAggregationService service = new EventAggregationService(tasks, focus, stats);
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 13, 12, 0);

    @Test
    void createdRefreshesCreatorDay() {
        TaskEntity task = new TaskEntity();
        task.setCreatorId(2L);
        task.setCreateTime(now);
        when(tasks.selectById(10L)).thenReturn(task);
        service.aggregate(new CollabEvent("TASK_CREATED", 2L, 1L, 10L, now));
        verify(stats).refresh(1L, 2L, now.toLocalDate());
    }

    @Test
    void doneRefreshesAssigneeInsteadOfManagerWhoOperated() {
        TaskEntity task = new TaskEntity();
        task.setStatus("DONE");
        task.setAssigneeId(3L);
        task.setDoneTime(now);
        when(tasks.selectById(10L)).thenReturn(task);
        service.aggregate(new CollabEvent("TASK_STATUS_CHANGED", 2L, 1L, 10L, now));
        verify(stats).refreshDoneAssignees(1L, now.toLocalDate());
        verify(stats).refresh(1L, 3L, now.toLocalDate());
    }

    @Test
    void unfinishedTaskDoesNotIncrementDone() {
        TaskEntity task = new TaskEntity();
        task.setStatus("DOING");
        when(tasks.selectById(10L)).thenReturn(task);
        service.aggregate(new CollabEvent("TASK_STATUS_CHANGED", 2L, 1L, 10L, now));
        verifyNoInteractions(stats);
    }

    @Test
    void endedFocusRefreshesEndDateAndLoginHasNoTeamStat() {
        FocusRecordEntity record = new FocusRecordEntity();
        record.setUserId(3L);
        record.setEndTime(now);
        when(focus.selectById(20L)).thenReturn(record);
        service.aggregate(new CollabEvent("FOCUS_ENDED", 3L, 1L, 20L, now));
        service.aggregate(new CollabEvent("LOGIN", 3L, null, 3L, now));
        verify(stats).refresh(1L, 3L, now.toLocalDate());
        verifyNoMoreInteractions(stats);
    }
}
