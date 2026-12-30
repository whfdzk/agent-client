package com.chenqian.desk.cost;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kf_usage")
public class Usage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long convId;
    /** answer 回答顾客，suggest 建议回复，draft 知识草稿，summary 前情 */
    private String purpose;
    private String model;
    /** main 主力模型，cheap 便宜的，cache 没调模型 */
    private String tier;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer savedTokens;
    /** 单位是百万分之一元 */
    private Long cost;
    private Integer estimated;
}
