package com.chenqian.desk.learn;

import com.chenqian.desk.ai.ChatModel;
import com.chenqian.desk.ai.Prompts;
import com.chenqian.desk.chat.ChatService;
import com.chenqian.desk.chat.MessageVO;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.config.Versions;
import com.chenqian.desk.cost.CostService;
import com.chenqian.desk.cost.Tier;
import com.chenqian.desk.kb.Doc;
import com.chenqian.desk.kb.DocService;
import com.chenqian.desk.shop.ProductNames;
import com.chenqian.desk.ticket.Ticket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 人教会 AI：客服处理完一张工单，把答案变成知识，下次同样的问题 AI 自己就能答。
 *   第一版：什么都不做，等人有空了自己写文章。
 *   第二版：结单就自动生成一篇、直接进库。快，但客服随口说的、只对这一位顾客有效的话也进去了；政策改了，旧文章还在，两种说法打架。
 *   第三版：先放着等审核，管理员看过、改过才进库，被替掉的旧文章同时作废。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LearnService {

    private static final Map<String, String> CATEGORY = Map.of("安全", "故障排查", "售后", "售后政策", "退款", "售后政策");

    private final ChatModel model;
    private final CostService costService;
    private final ChatService chatService;
    private final DocService docService;
    private final ProductNames productNames;
    private final Versions versions;

    /** 返回草稿的编号，没生成就是 null。写草稿失败不能影响结单 */
    public Long learn(Ticket t, String resolution, long agentId) {
        int version = versions.learn();
        if (version == 1) {
            return null;
        }
        try {
            String question = questionOf(t);
            DocService.Edit draft = write(t, question, Privacy.clean(resolution), agentId);
            return docService.create(draft, version == 2 ? Doc.PUBLISHED : Doc.DRAFT, "ticket", t.getId()).getId();
        } catch (RuntimeException e) {
            log.warn("工单 {} 的知识草稿没写出来：{}", t.getId(), e.getMessage());
            return null;
        }
    }

    private String questionOf(Ticket t) {
        String fromHandoff = t.getHandoff() == null ? "" : Json.tree(t.getHandoff()).path("question").asString("");
        return Privacy.clean(fromHandoff.isBlank() ? t.getTitle() : fromHandoff);
    }

    private DocService.Edit write(Ticket t, String question, String resolution, long agentId) {
        List<MessageVO> messages = t.getConvId() == null ? List.of() : chatService.all(t.getConvId());
        String replies = Privacy.clean(messages.stream().filter(m -> "agent".equals(m.sender())).map(MessageVO::text)
                .collect(Collectors.joining("\n")));
        StringBuilder text = new StringBuilder();
        ChatModel.Usage used = model.stream(costService.modelName(Tier.MAIN), Prompts.draft(question, resolution, replies),
                text::append, () -> false);
        costService.record(agentId, t.getConvId(), "draft", Tier.MAIN, used);

        String[] parts = text.toString().strip().split("\n", 2);
        String title = parts[0].replaceFirst("^#+\\s*", "").strip();
        String content = parts.length > 1 && !parts[1].isBlank() ? parts[1].strip() : resolution;
        Set<Long> products = productNames.mentioned(question + title);
        return new DocService.Edit(title.length() > 60 ? title.substring(0, 60) : title, CATEGORY.getOrDefault(t.getCategory(), "其他"),
                products.size() == 1 ? products.iterator().next() : null, content, null);
    }
}
