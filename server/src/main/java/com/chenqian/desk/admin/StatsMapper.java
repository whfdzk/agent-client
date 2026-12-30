package com.chenqian.desk.admin;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 管理端的统计，跨好几张表，放在一起。一次咨询只有顾客说过话（有标题）才算数 */
@Mapper
public interface StatsMapper {

    @Select("""
            SELECT DATE_FORMAT(c.created_at, '%Y-%m-%d') AS day, COUNT(*) AS convs,
                   SUM(EXISTS (SELECT 1 FROM kf_ticket t WHERE t.conv_id = c.id AND t.reason <> '顾客申请退款')) AS transferred
            FROM kf_conversation c WHERE c.created_at >= #{since} AND c.title <> '' GROUP BY day
            """)
    List<Map<String, Object>> convsPerDay(@Param("since") LocalDateTime since);

    @Select("""
            SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, SUM(prompt_tokens + completion_tokens) AS tokens, SUM(cost) AS cost,
                   SUM(tier = 'main') AS main, SUM(tier = 'cheap') AS cheap, SUM(tier = 'cache') AS cached
            FROM kf_usage WHERE created_at >= #{since} GROUP BY day
            """)
    List<Map<String, Object>> usagePerDay(@Param("since") LocalDateTime since);

    @Select("""
            SELECT COUNT(*) AS answers, COALESCE(SUM(feedback = 1), 0) AS up, COALESCE(SUM(feedback = -1), 0) AS down
            FROM kf_message WHERE sender = 'ai' AND question_id IS NOT NULL AND created_at >= #{since}
            """)
    Map<String, Object> answers(@Param("since") LocalDateTime since);

    @Select("SELECT COUNT(*) FROM kf_ticket WHERE created_at >= #{since}")
    long tickets(@Param("since") LocalDateTime since);

    @Select("SELECT COALESCE(AVG(TIMESTAMPDIFF(SECOND, created_at, taken_at)), 0) FROM kf_ticket WHERE created_at >= #{since} AND taken_at IS NOT NULL")
    double averageWaitSeconds(@Param("since") LocalDateTime since);

    @Select("SELECT COUNT(*) FROM kf_ticket WHERE status = 'open'")
    long waiting();

    @Select("SELECT COUNT(*) FROM kf_ticket WHERE status <> 'done' AND due_at < NOW(3)")
    long overdue();

    @Select("SELECT reason, COUNT(*) AS count FROM kf_ticket WHERE created_at >= #{since} GROUP BY reason ORDER BY count DESC LIMIT 12")
    List<Map<String, Object>> reasons(@Param("since") LocalDateTime since);

    @Select("""
            SELECT m.id AS messageId, m.conv_id AS convId, q.content AS question, m.content AS answer, m.created_at AS at
            FROM kf_message m LEFT JOIN kf_message q ON q.id = m.question_id
            WHERE m.feedback = -1 AND m.created_at >= #{since} ORDER BY m.id DESC LIMIT 50
            """)
    List<Map<String, Object>> badAnswers(@Param("since") LocalDateTime since);

    @Select("""
            SELECT title AS question, COUNT(*) AS count FROM kf_ticket
            WHERE reason = '知识库里没找到' AND created_at >= #{since} GROUP BY title ORDER BY count DESC, MAX(id) DESC LIMIT 30
            """)
    List<Map<String, Object>> missed(@Param("since") LocalDateTime since);

    @Select("""
            SELECT COUNT(*) AS calls, COALESCE(SUM(prompt_tokens + completion_tokens), 0) AS tokens, COALESCE(SUM(cost), 0) AS cost,
                   COALESCE(SUM(saved_tokens), 0) AS saved, COALESCE(SUM(tier = 'cache'), 0) AS cached, COALESCE(SUM(tier = 'cheap'), 0) AS cheap
            FROM kf_usage WHERE created_at >= #{since}
            """)
    Map<String, Object> usageTotal(@Param("since") LocalDateTime since);

    @Select("""
            SELECT purpose, COUNT(*) AS calls, SUM(prompt_tokens + completion_tokens) AS tokens, SUM(cost) AS cost
            FROM kf_usage WHERE created_at >= #{since} GROUP BY purpose ORDER BY cost DESC
            """)
    List<Map<String, Object>> usageByPurpose(@Param("since") LocalDateTime since);

    @Select("""
            SELECT u.user_id AS userId, x.nickname, COUNT(*) AS calls, SUM(u.prompt_tokens + u.completion_tokens) AS tokens, SUM(u.cost) AS cost
            FROM kf_usage u JOIN kf_user x ON x.id = u.user_id WHERE u.created_at >= #{since}
            GROUP BY u.user_id, x.nickname ORDER BY tokens DESC LIMIT 20
            """)
    List<Map<String, Object>> usageByUser(@Param("since") LocalDateTime since);
}
