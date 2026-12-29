package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.ChatConversationMemberEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ChatConversationMemberMapper extends BaseMapper<ChatConversationMemberEntity> {
    @Select("""
            SELECT tm.user_id FROM team_member tm
            JOIN user u ON u.id=tm.user_id AND u.deleted=0 AND u.status=1
            JOIN team t ON t.id=tm.team_id AND t.deleted=0
            WHERE tm.team_id=#{teamId} AND tm.deleted=0
            """)
    List<Long> activeTeam(Long teamId);

    @Select("""
            SELECT cm.user_id FROM chat_conversation_member cm
            JOIN chat_conversation c ON c.id=cm.conversation_id AND c.deleted=0
            JOIN team_member tm ON tm.team_id=c.team_id AND tm.user_id=cm.user_id AND tm.deleted=0
            JOIN user u ON u.id=cm.user_id AND u.deleted=0 AND u.status=1
            WHERE cm.conversation_id=#{id} AND cm.deleted=0
            """)
    List<Long> recipients(Long id);

    @Update("""
            UPDATE chat_conversation_member SET last_read_message_id=#{messageId}
            WHERE conversation_id=#{id} AND user_id=#{userId} AND deleted=0
              AND COALESCE(last_read_message_id,0) < #{messageId}
            """)
    int advance(Long id, Long userId, Long messageId);
}
