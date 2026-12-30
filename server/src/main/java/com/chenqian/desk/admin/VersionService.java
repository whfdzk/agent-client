package com.chenqian.desk.admin;

import com.chenqian.desk.common.BizException;
import com.chenqian.desk.config.Versions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 四个亮点的三版说明和当场切换 */
@Service
@RequiredArgsConstructor
public class VersionService {

    public record Option(int version, String title, String desc) {}

    public record Item(String key, String name, int current, List<Option> options) {}

    private record Def(String key, String name, List<Option> options) {}

    private static final List<Def> DEFS = List.of(
            def("handoff", "答不了就转人",
                    "让模型自己判断", "在提示词里跟它说“答不了就说转人工”。准不准全看它当时怎么想，它往往觉得自己能答。",
                    "没查到资料就转", "拦得住瞎编。可“冒烟了”正好能搜到“冒白烟是正常的”，它就照着念了。",
                    "按业务分风险，带前情", "安全、赔偿这些不管搜没搜到都转；转的时候把聊过什么、试过什么、订单一起带过去。"),
            def("kb", "知识库问答",
                    "整篇塞进去", "把文章一篇篇塞给模型，塞到装不下为止。每问一句都付几千字的钱，后面的文章还进不去。",
                    "切块按向量搜", "只给最像的几块，省钱。相近商品的同一件事、E1 这种代码容易搜错。",
                    "两路搜再排序，附出处", "关键词和向量各搜一遍再合起来排，说的是哪个商品就优先哪个，回答标上出处能点开看。"),
            def("learn", "人教会它",
                    "人工整理文档", "谁有空谁写。同样的问题，客服每天答十遍。",
                    "结单自动生成，直接进库", "快。但随口说的、只对一位顾客有效的话也进去了，新旧两种说法还会打架。",
                    "人审过才进库，旧的作废", "自动写好草稿，管理员对着旧文章看过、改过再放行，被替掉的同时作废。"),
            def("cost", "费用和限流",
                    "不管", "谁都能一直问。有人写个脚本刷一晚上，一个月的预算就没了。",
                    "按人限次数", "拦得住刷的人，也拦得住认真咨询的老顾客。",
                    "按 token 记账，超了换便宜的", "用多了换便宜模型，再多就直接给资料原文，不会不理他；同样的问题用现成答案。"));

    private final Versions versions;

    public List<Item> list() {
        Map<String, Integer> now = versions.all();
        return DEFS.stream().map(d -> new Item(d.key, d.name, now.get(d.key), d.options)).toList();
    }

    public void change(String key, int version) {
        if (!Versions.KEYS.contains(key) || version < 1 || version > 3) {
            throw new BizException("没有这个版本");
        }
        versions.set(key, version);
    }

    private static Def def(String key, String name, String... t) {
        return new Def(key, name, List.of(new Option(1, t[0], t[1]), new Option(2, t[2], t[3]), new Option(3, t[4], t[5])));
    }
}
