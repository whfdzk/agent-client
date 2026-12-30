package com.chenqian.desk.kb;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kf_chunk")
public class Chunk {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long docId;
    private Integer seq;
    private String section;
    private String text;
    /** 向量是哪个模型算的 */
    private String model;
    private byte[] vector;
}
