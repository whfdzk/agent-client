package com.chenqian.desk.admin;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kf_eval_case")
public class EvalCase {
    private Integer id;
    /** dev 调参数用，test 正式测用 */
    private String setName;
    /** answer 知识库里有，risk 必须转人工，unknown 知识库里没有，也该转 */
    private String kind;
    private String question;
    private Long docId;
    private String section;
}
