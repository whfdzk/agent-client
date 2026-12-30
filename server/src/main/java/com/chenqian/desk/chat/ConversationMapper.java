package com.chenqian.desk.chat;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {

    /** 只有 AI 在答的才能转人工。顾客点了转人工，同时 AI 也判断要转，只会建一张工单 */
    @Update("UPDATE kf_conversation SET status = 'waiting' WHERE id = #{id} AND status = 'ai'")
    int toWaiting(@Param("id") long id);

    @Update("UPDATE kf_conversation SET ticket_id = #{ticketId} WHERE id = #{id}")
    int setTicket(@Param("id") long id, @Param("ticketId") long ticketId);

    @Update("UPDATE kf_conversation SET status = 'human', agent_id = #{agentId} WHERE id = #{id} AND status IN ('ai', 'waiting')")
    int toHuman(@Param("id") long id, @Param("agentId") long agentId);

    @Update("UPDATE kf_conversation SET status = 'ai', agent_id = NULL WHERE id = #{id} AND status IN ('waiting', 'human')")
    int backToAi(@Param("id") long id);

    @Update("UPDATE kf_conversation SET status = 'closed', closed_at = NOW(3) WHERE id = #{id} AND status <> 'closed'")
    int close(@Param("id") long id);

    @Update("""
            UPDATE kf_conversation SET last_text = #{text}, last_at = NOW(3), title = IF(title = '' AND #{first}, #{text}, title)
            WHERE id = #{id}
            """)
    int touch(@Param("id") long id, @Param("text") String text, @Param("first") boolean first);
}
