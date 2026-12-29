package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("chat_conversation")
public class ChatConversationEntity extends BaseEntity {
    private Long teamId;
    private String type;
    private String name;
    private Long ownerId;
    private String directKey;

    public String getDirectKey() { return directKey; }
    public void setDirectKey(String directKey) { this.directKey = directKey; }
    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
}
