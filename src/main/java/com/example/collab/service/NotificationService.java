package com.example.collab.service;

import com.example.collab.common.PageVO;
import com.example.collab.vo.NotificationVO;

public interface NotificationService {
    PageVO<NotificationVO> list(Long userId, Boolean unread, long pageNum, long pageSize);
    long unreadCount(Long userId);
    void read(Long userId, Long id);
    void readAll(Long userId);
}
