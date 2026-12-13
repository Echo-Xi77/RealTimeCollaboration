package com.example.collab.websocket;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "WebSocket 服务端消息")
public class WsMessage {

    @Schema(description = "消息类型")
    private String type;
    @Schema(description = "消息数据")
    private Map<String, Object> data;

    public WsMessage() {
    }

    public WsMessage(String type, Map<String, Object> data) {
        this.type = type;
        this.data = data;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Map<String, Object> getData() { return data; }
    public void setData(Map<String, Object> data) { this.data = data; }
}
