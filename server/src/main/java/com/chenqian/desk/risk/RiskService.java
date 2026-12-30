package com.chenqian.desk.risk;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.common.BizException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * 看一句话碰没碰到转人工的规则。
 * 用写死的词，不问模型：冒烟、漏电这种事，不能指望模型“觉得”该不该转。规则能看见、能改、能算清楚漏了几道。
 */
@Service
@RequiredArgsConstructor
public class RiskService {

    private static final Set<String> CATEGORIES = Set.of("咨询", "售后", "退款", "安全", "投诉");

    public record Hit(long ruleId, String level, String category, String rule, String word) {
        public boolean high() {
            return "high".equals(level);
        }
    }

    private final RiskRuleMapper mapper;
    private volatile List<RiskRule> rules = List.of();

    @PostConstruct
    void load() {
        // 高风险的排前面：一句话同时碰到两条，按重的来
        rules = mapper.selectList(Wrappers.<RiskRule>lambdaQuery().eq(RiskRule::getEnabled, 1)
                .last("ORDER BY level = 'high' DESC, id"));
    }

    /** 没碰到返回 null */
    public Hit check(String text) {
        String t = text.toLowerCase().replace(" ", "");
        for (RiskRule r : rules) {
            for (String group : r.getWords().split("[,，]")) {
                boolean all = !group.isBlank() && Arrays.stream(group.split("[+＋]")).allMatch(w -> t.contains(w.trim().toLowerCase()));
                if (all) {
                    return new Hit(r.getId(), r.getLevel(), r.getCategory(), r.getName(), group.trim());
                }
            }
        }
        return null;
    }

    public void countHit(Hit hit) {
        mapper.hit(hit.ruleId());
    }

    // ---------- 管理端改规则 ----------

    public List<RiskRule> all() {
        return mapper.selectList(Wrappers.<RiskRule>lambdaQuery().last("ORDER BY level = 'high' DESC, id"));
    }

    public RiskRule save(Long id, RiskRule req) {
        String words = req.getWords() == null ? "" : req.getWords().trim();
        if (req.getName() == null || req.getName().isBlank() || req.getName().length() > 20 || words.isEmpty() || words.length() > 500) {
            throw new BizException("名字要 1 到 20 个字，词要 1 到 500 个字");
        }
        if (!Set.of("high", "mid").contains(req.getLevel()) || !CATEGORIES.contains(req.getCategory())) {
            throw new BizException("级别或分类不对");
        }
        RiskRule r = new RiskRule();
        r.setId(id);
        r.setName(req.getName().trim());
        r.setCategory(req.getCategory());
        r.setLevel(req.getLevel());
        r.setWords(words);
        r.setEnabled(req.getEnabled() != null && req.getEnabled() == 0 ? 0 : 1);
        if (id == null) {
            mapper.insert(r);
        } else if (mapper.updateById(r) == 0) {
            throw new BizException("没有这条规则");
        }
        load();
        return mapper.selectById(r.getId());
    }

    public void delete(long id) {
        mapper.deleteById(id);
        load();
    }
}
