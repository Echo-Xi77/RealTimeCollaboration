package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.ChatMessageEntity;
import com.example.collab.vo.ChatMessageVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessageEntity> {
    @Select("""
            SELECT m.id,m.conversation_id,c.team_id,m.sender_id,u.nickname,m.content,m.message_type,m.create_time
            FROM chat_message m JOIN chat_conversation c ON c.id=m.conversation_id
            JOIN user u ON u.id=m.sender_id
            WHERE m.conversation_id=#{id} AND m.deleted=0 AND (#{before} IS NULL OR m.id < #{before})
            ORDER BY m.id DESC LIMIT #{size}
            """)
    List<ChatMessageVO> history(Long id, Long before, int size);
}
