package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("chat_conversation_member")
public class ChatConversationMemberEntity extends BaseEntity {
    private Long conversationId;
    private Long userId;
    private String memberRole;
    private Long lastReadMessageId;
    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getMemberRole() { return memberRole; }
    public void setMemberRole(String memberRole) { this.memberRole = memberRole; }
    public Long getLastReadMessageId() { return lastReadMessageId; }
    public void setLastReadMessageId(Long lastReadMessageId) { this.lastReadMessageId = lastReadMessageId; }
}
