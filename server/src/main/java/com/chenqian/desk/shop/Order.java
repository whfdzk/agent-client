package com.chenqian.desk.shop;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("kf_order")
public class Order {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private Long productId;
    private BigDecimal amount;
    /** paid 待发货，shipped 运输中，signed 已签收，refunding 退款中，refunded 已退款 */
    private String status;
    private String expressCompany;
    private String expressNo;
    private String expressStep;
    private LocalDateTime paidAt;
    private LocalDateTime shippedAt;
    private LocalDateTime signedAt;
}
