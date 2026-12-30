package com.chenqian.desk.shop;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("kf_refund")
public class Refund {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long userId;
    private BigDecimal amount;
    private String reason;
    /** pending 等客服处理，approved 同意，rejected 拒绝 */
    private String status;
    private Long ticketId;
    /** 还没被拒绝时等于 orderId，靠唯一索引保证一个订单不会退两次 */
    private Long openOrder;
    private Long handledBy;
    private String handleNote;
}
