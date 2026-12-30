package com.chenqian.desk.chat;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kf_message")
public class Message {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long convId;
    /** customer 顾客，ai，agent 客服，system 系统提示 */
    private String sender;
    private Long senderId;
    /** text 文字，orders 订单卡片，refund 退款申请单 */
    private String type;
    private String content;
    /** AI 的回答对应顾客的哪一句 */
    private Long questionId;
    private Integer feedback;
    private LocalDateTime createdAt;
}
