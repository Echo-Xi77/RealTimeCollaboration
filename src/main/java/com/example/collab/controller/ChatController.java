package com.example.collab.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import com.example.collab.common.Result;
import com.example.collab.dto.ChatDirectRequest;
import com.example.collab.dto.ChatGroupCreateRequest;
import com.example.collab.dto.ChatMessageRequest;
import com.example.collab.security.UserContext;
import com.example.collab.service.ChatService;
import com.example.collab.vo.ChatConversationVO;
import com.example.collab.vo.ChatMessageVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@Tag(name = "团队聊天")
@Validated
@RestController
@RequestMapping("/api")
public class ChatController {
    private final ChatService chatService;
    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/teams/{teamId}/chat/conversations")
    public Result<List<ChatConversationVO>> conversations(@PathVariable @Positive Long teamId) {
        return Result.success(chatService.conversations(UserContext.requireUserId(), teamId));
    }

    @PostMapping("/teams/{teamId}/chat/direct")
    public Result<ChatConversationVO> direct(@PathVariable @Positive Long teamId,
            @Valid @RequestBody ChatDirectRequest request) {
        return Result.success(chatService.direct(UserContext.requireUserId(), teamId, request));
    }

    @PostMapping("/teams/{teamId}/chat/groups")
    public Result<ChatConversationVO> group(@PathVariable @Positive Long teamId,
            @Valid @RequestBody ChatGroupCreateRequest request) {
        return Result.success(chatService.group(UserContext.requireUserId(), teamId, request));
    }

    @GetMapping("/chat/conversations/{conversationId}/messages")
    public Result<List<ChatMessageVO>> messages(@PathVariable @Positive Long conversationId,
            @RequestParam(required = false) @Positive Long before,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit) {
        return Result.success(chatService.messages(UserContext.requireUserId(), conversationId, before, limit));
    }

    @PostMapping("/chat/conversations/{conversationId}/messages")
    public Result<ChatMessageVO> send(@PathVariable @Positive Long conversationId,
            @Valid @RequestBody ChatMessageRequest request) {
        return Result.success(chatService.send(UserContext.requireUserId(), conversationId, request));
    }

    @PostMapping("/chat/conversations/{conversationId}/read")
    public Result<Void> read(@PathVariable @Positive Long conversationId,
            @RequestParam @Positive Long messageId) {
        chatService.read(UserContext.requireUserId(), conversationId, messageId);
        return Result.success();
    }

}
