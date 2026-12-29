package com.example.collab.dto;
import jakarta.validation.constraints.NotNull;
public class ChatDirectRequest {
    @NotNull private Long userId;
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}
