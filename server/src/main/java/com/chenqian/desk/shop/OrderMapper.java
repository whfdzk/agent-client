package com.chenqian.desk.shop;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /** 只有还没退的订单才能进入退款中，两个请求同时来也只有一个改得动 */
    @Update("UPDATE kf_order SET status = 'refunding' WHERE id = #{id} AND status IN ('paid', 'shipped', 'signed')")
    int startRefund(@Param("id") long id);

    @Update("UPDATE kf_order SET status = 'refunded' WHERE id = #{id} AND status = 'refunding'")
    int finishRefund(@Param("id") long id);

    /** 退款被拒绝，回到原来的状态：看它发没发货、签没签收就知道 */
    @Update("""
            UPDATE kf_order SET status = CASE WHEN signed_at IS NOT NULL THEN 'signed'
                                              WHEN shipped_at IS NOT NULL THEN 'shipped' ELSE 'paid' END
            WHERE id = #{id} AND status = 'refunding'
            """)
    int cancelRefund(@Param("id") long id);
}
