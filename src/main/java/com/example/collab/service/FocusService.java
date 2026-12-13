package com.example.collab.service;

import com.example.collab.dto.FocusFinishRequest;
import com.example.collab.dto.FocusStartRequest;
import com.example.collab.vo.FocusMyVO;
import com.example.collab.vo.FocusVO;

public interface FocusService {
    FocusVO start(Long userId, FocusStartRequest request);
    FocusVO finish(Long userId, FocusFinishRequest request);
    FocusMyVO my(Long userId);
}
