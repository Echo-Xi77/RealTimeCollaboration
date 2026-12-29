package com.example.collab.service;

import com.example.collab.dto.ChatDirectRequest;
import com.example.collab.dto.ChatGroupCreateRequest;
import com.example.collab.dto.ChatMessageRequest;
import com.example.collab.vo.ChatConversationVO;
import com.example.collab.vo.ChatMessageVO;
import java.util.List;

public interface ChatService {
    List<ChatConversationVO> conversations(Long userId, Long teamId);
    ChatConversationVO direct(Long userId, Long teamId, ChatDirectRequest request);
    ChatConversationVO group(Long userId, Long teamId, ChatGroupCreateRequest request);
    List<ChatMessageVO> messages(Long userId, Long conversationId, Long before, int limit);
    ChatMessageVO send(Long userId, Long conversationId, ChatMessageRequest request);
    void read(Long userId, Long conversationId, Long messageId);
}
