package com.chenqian.desk.chat;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kf_conversation")
public class Conversation {
    public static final String AI = "ai";
    public static final String WAITING = "waiting";
    public static final String HUMAN = "human";
    public static final String CLOSED = "closed";

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long customerId;
    private String status;
    private Long agentId;
    private Long ticketId;
    private String title;
    private String lastText;
    private Integer rating;
    private LocalDateTime createdAt;
    private LocalDateTime lastAt;
    private LocalDateTime closedAt;
}
