package com.example.collab.websocket;

import com.example.collab.mapper.UserMapper;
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
    private final UserMapper userMapper;

    public CollabWebSocketHandler(WsSessionManager sessionManager, ObjectMapper objectMapper,
                                  UserMapper userMapper) {
        this.sessionManager = sessionManager;
        this.objectMapper = objectMapper;
        this.userMapper = userMapper;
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
        Map<String, Object> request = objectMapper.readValue(message.getPayload(), new TypeReference<>() {});
        if ("PING".equals(request.get("type"))) {
            sessionManager.sendToUser(getUserId(session), new WsMessage("PONG", Map.of()));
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
