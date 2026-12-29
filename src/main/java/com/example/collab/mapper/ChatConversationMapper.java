package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.ChatConversationEntity;
import com.example.collab.vo.ChatConversationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ChatConversationMapper extends BaseMapper<ChatConversationEntity> {
    @Select("""
            SELECT c.id, c.team_id, c.type, COALESCE(peer.nickname, c.name), c.owner_id,
                   LEFT(lastMsg.content, 100), lastMsg.create_time,
                   (SELECT COUNT(*) FROM chat_message m WHERE m.conversation_id=c.id AND m.deleted=0
                      AND m.id > COALESCE(me.last_read_message_id,0) AND m.sender_id != #{userId}),
                   (SELECT COUNT(*) FROM chat_conversation_member cm WHERE cm.conversation_id=c.id AND cm.deleted=0)
            FROM chat_conversation_member me
            JOIN chat_conversation c ON c.id=me.conversation_id AND c.deleted=0
            JOIN team_member tm ON tm.team_id=c.team_id AND tm.user_id=me.user_id AND tm.deleted=0
            JOIN team t ON t.id=c.team_id AND t.deleted=0
            LEFT JOIN chat_conversation_member other ON c.type='DIRECT' AND other.conversation_id=c.id
                 AND other.user_id != me.user_id AND other.deleted=0
            LEFT JOIN user peer ON peer.id=other.user_id
            LEFT JOIN chat_message lastMsg ON lastMsg.id=(
                SELECT MAX(id) FROM chat_message WHERE conversation_id=c.id AND deleted=0)
            WHERE me.user_id=#{userId} AND me.deleted=0 AND c.team_id=#{teamId}
              AND (#{id} IS NULL OR c.id=#{id})
            ORDER BY lastMsg.id DESC,c.id DESC
            """)
    List<ChatConversationVO> summaries(Long userId, Long teamId, Long id);

    @Select("""
            SELECT c.* FROM chat_conversation c
            JOIN chat_conversation_member cm ON cm.conversation_id=c.id AND cm.deleted=0
            JOIN team_member tm ON tm.user_id=cm.user_id AND tm.team_id=c.team_id AND tm.deleted=0
            JOIN team t ON t.id=c.team_id AND t.deleted=0
            WHERE c.id=#{id} AND cm.user_id=#{userId} AND c.deleted=0
            """)
    ChatConversationEntity accessible(Long id, Long userId);

    @Select("SELECT id FROM chat_conversation WHERE id=#{id} AND deleted=0 FOR UPDATE")
    Long lock(Long id);

    @Select("SELECT id FROM chat_conversation WHERE team_id=#{teamId} AND direct_key=#{key} AND deleted=0")
    Long directId(Long teamId, String key);

    @Update("""
            UPDATE chat_conversation c JOIN chat_conversation_member cm ON cm.conversation_id=c.id
            SET cm.deleted=1, c.deleted=IF(c.type='DIRECT',1,c.deleted), c.direct_key=NULL
            WHERE c.team_id=#{teamId} AND cm.user_id=#{userId} AND cm.deleted=0
            """)
    void revoke(Long teamId, Long userId);
}
