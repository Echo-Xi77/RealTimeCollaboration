package com.example.collab.vo;

import java.time.LocalDateTime;

public record ChatConversationVO(Long id, Long teamId, String type, String name, Long ownerId,
                                 String lastMessage, LocalDateTime lastMessageTime,
                                 long unreadCount, int memberCount) {}
