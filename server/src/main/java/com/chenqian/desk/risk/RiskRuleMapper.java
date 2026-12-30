package com.chenqian.desk.risk;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface RiskRuleMapper extends BaseMapper<RiskRule> {

    @Update("UPDATE kf_risk_rule SET hits = hits + 1 WHERE id = #{id}")
    int hit(@Param("id") long id);
}
