package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("chat_message")
public class ChatMessageEntity extends BaseEntity {
    private Long conversationId;
    private Long senderId;
    private String content;
    private String messageType;
    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public Long getSenderId() { return senderId; }
    public void setSenderId(Long senderId) { this.senderId = senderId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }
}
