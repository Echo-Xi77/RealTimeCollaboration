package com.example.collab.service.impl;

import com.example.collab.common.AfterCommit;
import com.example.collab.mapper.TeamMapper;
import com.example.collab.websocket.WsMessage;
import com.example.collab.common.BizException;
import com.example.collab.dto.ChatDirectRequest;
import com.example.collab.dto.ChatGroupCreateRequest;
import com.example.collab.dto.ChatMessageRequest;
import com.example.collab.entity.ChatConversationEntity;
import com.example.collab.entity.ChatConversationMemberEntity;
import com.example.collab.entity.ChatMessageEntity;
import com.example.collab.mapper.ChatConversationMapper;
import com.example.collab.mapper.ChatConversationMemberMapper;
import com.example.collab.mapper.ChatMessageMapper;
import com.example.collab.service.ChatService;
import com.example.collab.vo.ChatConversationVO;
import com.example.collab.vo.ChatMessageVO;
import com.example.collab.websocket.WsSessionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ChatServiceImpl implements ChatService {
    private final ChatConversationMapper conversations;
    private final ChatConversationMemberMapper members;
    private final ChatMessageMapper messages;
    private final TeamMapper teams;
    private final WsSessionManager sockets;

    public ChatServiceImpl(ChatConversationMapper conversations, ChatConversationMemberMapper members,
                           ChatMessageMapper messages, TeamMapper teams, WsSessionManager sockets) {
        this.conversations = conversations;
        this.members = members;
        this.messages = messages;
        this.teams = teams;
        this.sockets = sockets;
    }

    @Override
    public List<ChatConversationVO> conversations(Long userId, Long teamId) {
        if (!members.activeTeam(teamId).contains(userId)) {
            throw new BizException(403, "无权访问该团队");
        }
        return conversations.summaries(userId, teamId, null);
    }

    @Override
    @Transactional
    public ChatConversationVO direct(Long userId, Long teamId, ChatDirectRequest request) {
        Long peer = request.getUserId();
        if (peer.equals(userId)) {
            throw new BizException(400, "请选择其他成员");
        }
        Set<Long> participants = Set.of(userId, peer);
        checkParticipants(teamId, participants);
        String key = Math.min(userId, peer) + ":" + Math.max(userId, peer);
        Long existing = conversations.directId(teamId, key);
        if (existing != null) {
            return conversations.summaries(userId, teamId, existing).get(0);
        }
        return create(userId, teamId, participants, null, key);
    }

    @Override
    @Transactional
    public ChatConversationVO group(Long userId, Long teamId, ChatGroupCreateRequest request) {
        Set<Long> participants = new HashSet<>(request.userIds());
        participants.add(userId);
        if (participants.size() < 2) {
            throw new BizException(400, "请至少邀请一名队友");
        }
        checkParticipants(teamId, participants);
        return create(userId, teamId, participants, request.name().strip(), null);
    }

    private void checkParticipants(Long teamId, Set<Long> participants) {
        // 与加入、移除成员共用团队锁，双方并发发起私聊只创建一次。
        if (teams.lockById(teamId) == null || !new HashSet<>(members.activeTeam(teamId)).containsAll(participants)) {
            throw new BizException(403, "只能邀请本团队的有效成员");
        }
    }

    private ChatConversationVO create(Long userId, Long teamId, Set<Long> participants, String name, String key) {
        ChatConversationEntity room = new ChatConversationEntity();
        room.setTeamId(teamId);
        room.setType(key == null ? "GROUP" : "DIRECT");
        room.setDirectKey(key);
        room.setName(name);
        room.setOwnerId(userId);
        conversations.insert(room);
        for (Long id : participants) {
            ChatConversationMemberEntity member = new ChatConversationMemberEntity();
            member.setConversationId(room.getId());
            member.setUserId(id);
            member.setMemberRole(id.equals(userId) ? "OWNER" : "MEMBER");
            members.insert(member);
        }
        notifyMembers(room);
        return conversations.summaries(userId, teamId, room.getId()).get(0);
    }

    private ChatConversationEntity requireAccess(Long userId, Long id) {
        ChatConversationEntity room = conversations.accessible(id, userId);
        if (room == null) {
            throw new BizException(403, "无权访问该会话");
        }
        return room;
    }

    @Override
    public List<ChatMessageVO> messages(Long userId, Long id, Long before, int limit) {
        requireAccess(userId, id);
        List<ChatMessageVO> rows = messages.history(id, before, limit);
        Collections.reverse(rows);
        return rows;
    }

    @Override
    @Transactional
    public ChatMessageVO send(Long userId, Long id, ChatMessageRequest request) {
        conversations.lock(id);
        ChatConversationEntity room = requireAccess(userId, id);
        List<Long> recipients = members.recipients(id);
        if (!recipients.contains(userId) || recipients.size() < 2) {
            throw new BizException(403, "当前会话没有可接收消息的队友");
        }
        ChatMessageEntity row = new ChatMessageEntity();
        row.setConversationId(id);
        row.setSenderId(userId);
        row.setContent(request.getContent().strip());
        row.setMessageType("TEXT");
        messages.insert(row);
        notifyMembers(room);
        return messages.history(id, null, 1).get(0);
    }

    // 只推送会话变动。客户端按当前权限获取正文，断线重连也走同一条路径。
    private void notifyMembers(ChatConversationEntity room) {
        WsMessage change = new WsMessage("CHAT_MESSAGE",
                Map.of("teamId", room.getTeamId(), "conversationId", room.getId()));
        AfterCommit.run(() -> sockets.broadcastToUsers(members.recipients(room.getId()), change));
    }

    @Override
    @Transactional
    public void read(Long userId, Long id, Long messageId) {
        ChatConversationEntity room = requireAccess(userId, id);
        ChatMessageEntity message = messages.selectById(messageId);
        if (message == null || !id.equals(message.getConversationId())) {
            throw new BizException(400, "消息不属于当前会话");
        }
        if (members.advance(id, userId, messageId) > 0) {
            AfterCommit.run(() -> sockets.sendToUser(userId, new WsMessage("CHAT_READ",
                    Map.of("teamId", room.getTeamId(), "conversationId", id))));
        }
    }
}
