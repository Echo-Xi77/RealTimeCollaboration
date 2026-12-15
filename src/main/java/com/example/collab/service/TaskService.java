package com.example.collab.service;

import com.example.collab.common.PageVO;
import com.example.collab.dto.TaskRequest;
import com.example.collab.vo.MyTaskVO;
import com.example.collab.vo.TaskVO;

public interface TaskService {
    TaskVO create(Long userId, TaskRequest request);
    TaskVO update(Long userId, Long taskId, TaskRequest request);
    PageVO<TaskVO> list(Long userId, Long projectId, Boolean mine, String status, long pageNum, long pageSize);
    TaskVO updateStatus(Long userId, Long taskId, String status);
    PageVO<MyTaskVO> mine(Long userId, String status, long pageNum, long pageSize);
}
