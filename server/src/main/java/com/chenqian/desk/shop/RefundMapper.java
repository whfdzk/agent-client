package com.chenqian.desk.shop;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface RefundMapper extends BaseMapper<Refund> {

    /** 只有等处理的才能改。两个客服同时点，或者同一个人点了两下，第二下改不到 */
    @Update("""
            UPDATE kf_refund SET status = #{status}, handled_by = #{agentId}, handle_note = #{note}, handled_at = NOW(3),
                   open_order = IF(#{status} = 'rejected', NULL, open_order)
            WHERE id = #{id} AND status = 'pending'
            """)
    int handle(@Param("id") long id, @Param("status") String status, @Param("agentId") long agentId, @Param("note") String note);
}
