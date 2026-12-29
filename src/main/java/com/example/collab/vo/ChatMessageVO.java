package com.example.collab.vo;

import java.time.LocalDateTime;

public record ChatMessageVO(Long id, Long conversationId, Long teamId, Long senderId,
                            String senderName, String content, String messageType, LocalDateTime createTime) {}
