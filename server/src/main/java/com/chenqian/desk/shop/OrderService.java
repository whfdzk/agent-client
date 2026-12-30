package com.chenqian.desk.shop;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.Times;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final Map<String, String> STATUS = Map.of("paid", "待发货", "shipped", "运输中", "signed", "已签收",
            "refunding", "退款中", "refunded", "已退款");
    private static final Set<String> REFUNDABLE = Set.of("paid", "shipped", "signed");

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;

    /** 只能查自己的。编号从登录信息里来，不从顾客说的话里来 */
    public List<OrderVO> ofUser(long userId) {
        List<Order> orders = orderMapper.selectList(Wrappers.<Order>lambdaQuery().eq(Order::getUserId, userId)
                .orderByDesc(Order::getPaidAt).last("LIMIT 50"));
        return toVOs(orders);
    }

    public Order mustBeMine(long userId, long orderId) {
        Order o = orderMapper.selectById(orderId);
        if (o == null || o.getUserId() != userId) {
            throw new BizException(404, "没有这个订单");
        }
        return o;
    }

    public OrderVO vo(Order o) {
        return toVOs(List.of(o)).get(0);
    }

    private List<OrderVO> toVOs(List<Order> orders) {
        Map<Long, Product> products = new HashMap<>();
        productMapper.selectList(null).forEach(p -> products.put(p.getId(), p));
        return orders.stream().map(o -> {
            Product p = products.get(o.getProductId());
            return new OrderVO(o.getId(), o.getOrderNo(), p.getName(), p.getModel(), o.getAmount(), o.getStatus(),
                    STATUS.get(o.getStatus()), o.getExpressCompany(), o.getExpressNo(), o.getExpressStep(),
                    Times.millis(o.getPaidAt()), Times.millis(o.getShippedAt()), Times.millis(o.getSignedAt()),
                    REFUNDABLE.contains(o.getStatus()));
        }).toList();
    }
}
