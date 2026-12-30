package com.chenqian.desk.kb;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kf_doc")
public class Doc {
    public static final String DRAFT = "draft";
    public static final String PUBLISHED = "published";
    public static final String OBSOLETE = "obsolete";
    public static final String REJECTED = "rejected";

    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String category;
    private Long productId;
    private String content;
    private String status;
    /** manual 人写的，ticket 从工单来的 */
    private String source;
    private Long ticketId;
    private Long replacedBy;
    private Long reviewerId;
    private Long hits;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
