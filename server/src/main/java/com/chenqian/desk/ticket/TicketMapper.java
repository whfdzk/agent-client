package com.chenqian.desk.ticket;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface TicketMapper extends BaseMapper<Ticket> {

    /** 两个客服同时点接单，只有先到的那个改得动 */
    @Update("UPDATE kf_ticket SET status = 'doing', agent_id = #{agentId}, taken_at = NOW(3) WHERE id = #{id} AND status = 'open'")
    int take(@Param("id") long id, @Param("agentId") long agentId);

    @Update("""
            UPDATE kf_ticket SET status = 'done', resolution = #{resolution}, done_at = NOW(3)
            WHERE id = #{id} AND status = 'doing' AND agent_id = #{agentId}
            """)
    int finish(@Param("id") long id, @Param("agentId") long agentId, @Param("resolution") String resolution);

    @Update("UPDATE kf_ticket SET handoff = #{handoff} WHERE id = #{id}")
    int setHandoff(@Param("id") long id, @Param("handoff") String handoff);

    @Insert("INSERT INTO kf_ticket_log (ticket_id, actor, text) VALUES (#{ticketId}, #{actor}, #{text})")
    int log(@Param("ticketId") long ticketId, @Param("actor") String actor, @Param("text") String text);

    @Select("SELECT actor, text, created_at AS at FROM kf_ticket_log WHERE ticket_id = #{ticketId} ORDER BY id")
    List<Map<String, Object>> logs(@Param("ticketId") long ticketId);

    @Select("SELECT COUNT(*) FROM kf_ticket WHERE agent_id = #{agentId} AND status = 'done' AND done_at >= CURDATE()")
    long doneToday(@Param("agentId") long agentId);

    @Select("""
            SELECT COALESCE(ROUND(AVG(TIMESTAMPDIFF(SECOND, taken_at, done_at)) / 60, 1), 0) FROM kf_ticket
            WHERE agent_id = #{agentId} AND status = 'done' AND done_at >= CURDATE()
            """)
    double averageMinutes(@Param("agentId") long agentId);
}
