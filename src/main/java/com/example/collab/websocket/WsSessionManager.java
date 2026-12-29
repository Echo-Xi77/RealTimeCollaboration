package com.example.collab.websocket;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collab.entity.TeamMemberEntity;
import com.example.collab.mapper.TeamMemberMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WsSessionManager {

    private final ObjectMapper objectMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final ConcurrentHashMap<Long, Set<WebSocketSession>> sessionsByUser = new ConcurrentHashMap<>();

    public WsSessionManager(ObjectMapper objectMapper, TeamMemberMapper teamMemberMapper) {
        this.objectMapper = objectMapper;
        this.teamMemberMapper = teamMemberMapper;
    }

    public boolean register(Long userId, WebSocketSession session) {
        boolean[] firstSession = {false};
        sessionsByUser.compute(userId, (ignored, sessions) -> {
            Set<WebSocketSession> activeSessions = sessions == null
                    ? ConcurrentHashMap.newKeySet() : sessions;
            firstSession[0] = activeSessions.isEmpty();
            activeSessions.add(session);
            return activeSessions;
        });
        return firstSession[0];
    }

    public boolean unregister(Long userId, WebSocketSession session) {
        boolean[] lastSession = {false};
        sessionsByUser.computeIfPresent(userId, (ignored, sessions) -> {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                lastSession[0] = true;
                return null;
            }
            return sessions;
        });
        return lastSession[0];
    }

    public boolean isOnline(Long userId) {
        Set<WebSocketSession> sessions = sessionsByUser.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    public void sendToUser(Long userId, WsMessage message) {
        Set<WebSocketSession> sessions = sessionsByUser.get(userId);
        if (sessions != null) {
            sessions.forEach(session -> send(session, message));
        }
    }

    public void sendToSession(WebSocketSession session, WsMessage message) {
        send(session, message);
    }

    public void closeUserSessions(Long userId) {
        Set<WebSocketSession> sessions = sessionsByUser.remove(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        sessions.forEach(session -> close(session, CloseStatus.POLICY_VIOLATION));
        broadcastToUserTeams(userId, new WsMessage("ONLINE_STATUS", Map.of("online", false)));
    }

    public void broadcastToTeam(Long teamId, WsMessage message) {
        List<TeamMemberEntity> members = teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMemberEntity>()
                .eq(TeamMemberEntity::getTeamId, teamId));
        members.stream().map(TeamMemberEntity::getUserId).distinct()
                .forEach(userId -> sendToUser(userId, message));
    }

    public void broadcastToUsers(Iterable<Long> userIds, WsMessage message) {
        userIds.forEach(userId -> sendToUser(userId, message));
    }

    public void broadcastToUserTeams(Long userId, WsMessage message) {
        List<TeamMemberEntity> memberships = teamMemberMapper.selectList(new LambdaQueryWrapper<TeamMemberEntity>()
                .eq(TeamMemberEntity::getUserId, userId));
        memberships.stream().map(TeamMemberEntity::getTeamId).distinct().forEach(teamId -> {
            Map<String, Object> data = new LinkedHashMap<>();
            if (message.getData() != null) {
                data.putAll(message.getData());
            }
            data.put("teamId", teamId);
            broadcastToTeam(teamId, new WsMessage(message.getType(), data));
        });
    }

    private void send(WebSocketSession session, WsMessage message) {
        if (!session.isOpen()) {
            return;
        }
        try {
            String payload = objectMapper.writeValueAsString(message);
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(payload));
                }
            }
        } catch (IOException exception) {
            close(session, CloseStatus.SERVER_ERROR);
        }
    }

    private void close(WebSocketSession session, CloseStatus status) {
        if (!session.isOpen()) {
            return;
        }
        try {
            session.close(status);
        } catch (IOException ignored) {
            // The transport is already unavailable.
        }
    }
}
