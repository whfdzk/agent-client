package com.chenqian.desk.ticket;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kf_ticket")
public class Ticket {
    public static final String OPEN = "open";
    public static final String DOING = "doing";
    public static final String DONE = "done";

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long convId;
    private Long customerId;
    private Long agentId;
    private String title;
    private String category;
    private String risk;
    private String reason;
    /** 带给客服的前情，JSON */
    private String handoff;
    private String status;
    private String resolution;
    private LocalDateTime dueAt;
    private LocalDateTime createdAt;
    private LocalDateTime takenAt;
    private LocalDateTime doneAt;
}
