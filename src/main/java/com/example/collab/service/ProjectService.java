package com.example.collab.service;

import com.example.collab.dto.ProjectCreateRequest;
import com.example.collab.dto.ProjectUpdateRequest;
import com.example.collab.vo.ProjectVO;

import java.util.List;

public interface ProjectService {
    ProjectVO create(Long userId, ProjectCreateRequest request);
    List<ProjectVO> list(Long userId, Long teamId);
    ProjectVO get(Long userId, Long projectId);
    ProjectVO update(Long userId, Long projectId, ProjectUpdateRequest request);
    void archive(Long userId, Long projectId);
}
