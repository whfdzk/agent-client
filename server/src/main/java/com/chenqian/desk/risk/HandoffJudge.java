package com.chenqian.desk.risk;

import com.chenqian.desk.config.Settings;
import com.chenqian.desk.kb.SearchResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 该不该转人工。
 *   第一版：什么都不管，在提示词里跟模型说“你觉得答不了就说转人工”。准不准全看模型当时怎么想，而且它往往觉得自己能答。
 *   第二版：没搜到资料就转。能拦住瞎编，但“炸锅冒烟了”正好能搜到“炸锅冒白烟是正常现象”，它就照着念了。
 *   第三版：先看业务风险，碰到安全、赔偿这些，不管搜没搜到都转；没搜到的也转；中等风险的先答，再问要不要转。
 *           规则只认词，绕着弯说的会漏，所以提示词里还让模型再看一眼（见 Prompts），这一道要接真模型才有用。
 * 线上回答和离线评测用的是同一份判断，评测出来几道漏转，线上就会漏几道。
 */
@Component
@RequiredArgsConstructor
public class HandoffJudge {

    /** transfer 要不要转；offerHuman 不转，但回答下面放一个“转人工”按钮 */
    public record Decision(boolean transfer, boolean offerHuman, String risk, String category, String reason) {
        static final Decision NO = new Decision(false, false, "low", "咨询", "");
    }

    private final RiskService riskService;
    private final Settings settings;

    /** 还没去搜资料之前先看一眼。高风险的不用搜，也不能让 AI 开口 */
    public Decision before(int version, String question) {
        if (version < 3) {
            return Decision.NO;
        }
        RiskService.Hit hit = riskService.check(question);
        if (hit == null || !hit.high()) {
            return Decision.NO;
        }
        return new Decision(true, false, "high", hit.category(), hit.rule());
    }

    /** 搜完资料再看 */
    public Decision after(int version, String question, SearchResult found) {
        if (version == 1) {
            return Decision.NO;
        }
        // 整篇塞进去的没有“搜没搜到”这回事，只能算有
        boolean enough = found.whole() || found.enough() >= settings.number(Settings.ENOUGH);
        RiskService.Hit hit = version == 3 ? riskService.check(question) : null;
        String category = hit == null ? "咨询" : hit.category();
        String risk = hit == null ? "low" : "mid";
        if (!enough) {
            return new Decision(true, false, risk, category, "知识库里没找到");
        }
        return new Decision(false, hit != null, risk, category, hit == null ? "" : hit.rule());
    }
}
