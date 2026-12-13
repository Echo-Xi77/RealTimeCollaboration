package com.example.collab.websocket;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;

@Component
public class CollabWebSocketHandler extends TextWebSocketHandler {

    private final WsSessionManager sessionManager;
    private final ObjectMapper objectMapper;

    public CollabWebSocketHandler(WsSessionManager sessionManager, ObjectMapper objectMapper) {
        this.sessionManager = sessionManager;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = getUserId(session);
        if (sessionManager.register(userId, session)) {
            broadcastOnlineStatus(userId, true);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        Map<String, Object> request;
        try {
            request = objectMapper.readValue(message.getPayload(), new TypeReference<>() {});
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            return;
        }
        if (request == null) {
            return;
        }
        if ("PING".equals(request.get("type"))) {
            sessionManager.sendToSession(session, new WsMessage("PONG", Map.of()));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = getUserId(session);
        if (sessionManager.unregister(userId, session)) {
            broadcastOnlineStatus(userId, false);
        }
    }

    private Long getUserId(WebSocketSession session) {
        return (Long) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID_ATTRIBUTE);
    }

    private void broadcastOnlineStatus(Long userId, boolean online) {
        Map<String, Object> data = Map.of("userId", userId, "online", online);
        sessionManager.broadcastToUserTeams(userId, new WsMessage("ONLINE_STATUS", data));
    }
}
