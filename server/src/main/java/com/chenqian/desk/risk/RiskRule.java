package com.chenqian.desk.risk;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kf_risk_rule")
public class RiskRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    /** 建工单时归到哪一类 */
    private String category;
    /** high 马上转，不让 AI 答；mid 先答，再提醒可以转人工 */
    private String level;
    /** 逗号隔开。加号连着的要同时出现 */
    private String words;
    private Integer enabled;
    private Long hits;
}
