package com.chenqian.desk.chat;

import com.chenqian.desk.ai.ChatModel;
import com.chenqian.desk.ai.Prompts;
import com.chenqian.desk.ai.TokenCounter;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.config.AppProps;
import com.chenqian.desk.config.Versions;
import com.chenqian.desk.cost.AnswerCache;
import com.chenqian.desk.cost.CostService;
import com.chenqian.desk.cost.Tier;
import com.chenqian.desk.gateway.UserSockets;
import com.chenqian.desk.kb.DocMapper;
import com.chenqian.desk.kb.Retriever;
import com.chenqian.desk.kb.SearchResult;
import com.chenqian.desk.kb.SearchResult.Hit;
import com.chenqian.desk.risk.HandoffJudge;
import com.chenqian.desk.risk.HandoffJudge.Decision;
import com.chenqian.desk.risk.RiskService;
import com.chenqian.desk.ticket.HandoffService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * AI 回答一句话，从头到尾：
 * 打招呼 → 高风险直接转人工 → 查订单、办退款 → 看还让不让问 → 搜资料 → 没搜到就转 → 有现成答案就用 → 调模型，边生成边推 → 存下来、记账
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnswerService {

    private static final int HISTORY = 6;
    /** 攒这么久推一次。模型一个字一个字地吐，每个字都推一帧太浪费 */
    private static final int FLUSH_MS = 60;

    private final ChatService chatService;
    private final ToolService toolService;
    private final HandoffJudge judge;
    private final HandoffService handoffService;
    private final RiskService riskService;
    private final Retriever retriever;
    private final CostService costService;
    private final TokenCounter counter;
    private final AnswerCache cache;
    private final ChatModel model;
    private final DocMapper docMapper;
    private final UserSockets sockets;
    private final Versions versions;
    private final AppProps props;

    // 最多同时答 8 个，再排 100 个。模型慢起来一次要十几秒，不限的话线程会越开越多
    private final ThreadPoolExecutor pool = new ThreadPoolExecutor(8, 8, 1, TimeUnit.MINUTES,
            new ArrayBlockingQueue<>(100), r -> new Thread(r, "kf-ai"));
    /** 正在说的：编号 -> 谁的、要不要停 */
    private final Map<String, Speaking> speaking = new ConcurrentHashMap<>();

    private static final class Speaking {
        final long customerId;
        final long convId;
        volatile boolean stopped;

        Speaking(long customerId, long convId) {
            this.customerId = customerId;
            this.convId = convId;
        }
    }

    public void ask(Conversation conv, MessageVO question) {
        // 上一句还没说完又问了一句：上一句停下，说到哪算哪
        quiet(conv.getId());
        try {
            pool.execute(() -> safely(conv, question));
        } catch (RejectedExecutionException e) {
            chatService.offerHuman(conv.getId(), "问的人有点多，我忙不过来了。过一会儿再问，或者转人工。");
        }
    }

    public void stop(long customerId, String streamId) {
        Speaking s = speaking.get(streamId);
        if (s != null) {
            if (s.customerId != customerId) {
                throw new BizException(403, "只能停自己这边的");
            }
            s.stopped = true;
        }
    }

    /** 顾客转了人工、开了新的咨询，这段对话里正说着的就别说了，也别再花钱 */
    public void quiet(long convId) {
        speaking.values().stream().filter(s -> s.convId == convId).forEach(s -> s.stopped = true);
    }

    /** 不管哪一步出错，都不能让顾客干等着 */
    private void safely(Conversation conv, MessageVO question) {
        try {
            answer(conv, question);
        } catch (Exception e) {
            log.warn("回答出错，咨询 {}", conv.getId(), e);
            chatService.offerHuman(conv.getId(), "我这会儿有点问题，没答上来。你可以再问一次，或者转人工。");
        }
    }

    private void answer(Conversation conv, MessageVO question) {
        String text = question.text();
        String small = Intents.smallTalk(text);
        if (small != null) {
            say(conv.getId(), question.id(), Json.object().put("text", small));
            return;
        }
        RiskService.Hit hit = versions.handoff() == 3 ? riskService.check(text) : null;
        if (hit != null) {
            riskService.countHit(hit);
        }
        Decision before = judge.before(versions.handoff(), text);
        if (before.transfer()) {
            handoffService.transfer(conv, text, before);
            return;
        }
        if (toolService.handle(conv, question)) {
            return;
        }
        CostService.Pass pass = costService.enter(conv.getCustomerId());
        if (pass.blocked() != null) {
            chatService.offerHuman(conv.getId(), pass.blocked());
            return;
        }
        fromKnowledge(conv, question, pass.tier());
    }

    // ---------- 用知识库回答 ----------

    private void fromKnowledge(Conversation conv, MessageVO question, Tier tier) {
        String text = question.text();
        List<MessageVO> before = chatService.latest(conv.getId()).stream().filter(m -> m.id() < question.id()).toList();
        String search = withContext(before, text);
        String streamId = UUID.randomUUID().toString().replace("-", "");
        Speaking me = new Speaking(conv.getCustomerId(), conv.getId());
        speaking.put(streamId, me);
        push(conv, Json.object().put("t", "ai-start").put("convId", conv.getId()).put("streamId", streamId).put("demo", !props.ai().ready()));
        try {
            push(conv, frame("ai-step", conv, streamId, "正在翻资料"));
            SearchResult found = retriever.search(versions.kb(), search);
            Decision after = judge.after(versions.handoff(), text, found); // 业务和风险只看这一句，别被上一句带偏
            if (after.transfer()) {
                push(conv, frame("ai-end", conv, streamId, ""));
                handoffService.transfer(conv, text, after);
                return;
            }
            boolean standalone = search.equals(text) && cache.usable(text) && versions.cost() == 3 && !found.whole();
            AnswerCache.Saved saved = standalone ? cache.get(text, versions.kb()) : null;
            ObjectNode content;
            if (saved != null) {
                content = fromCache(conv, saved);
            } else if (tier == Tier.NONE) {
                content = excerpt(found);
            } else {
                content = fromModel(conv, before, text, found, tier, streamId, me, standalone);
            }
            push(conv, frame("ai-end", conv, streamId, ""));
            if (content == null) { // 模型自己说答不了
                handoffService.transfer(conv, text, new Decision(true, false, "low", "咨询", "AI 说自己答不了"));
                return;
            }
            if (after.offerHuman()) {
                content.put("offerHuman", true);
            }
            say(conv.getId(), question.id(), content);
        } catch (RuntimeException e) {
            // 说到一半出错，也要告诉页面“说完了”。不然那段话一直显示正在回答，顾客连下一句都问不了
            push(conv, frame("ai-end", conv, streamId, ""));
            throw e;
        } finally {
            speaking.remove(streamId);
        }
    }

    /** “那保修呢”这种话单独拿去搜什么也搜不到，把他上一句也带上 */
    private String withContext(List<MessageVO> before, String text) {
        boolean depends = text.length() < 8 || List.of("它", "这个", "那个", "那", "刚才").stream().anyMatch(text::startsWith);
        if (!depends) {
            return text;
        }
        List<MessageVO> asked = before.stream().filter(m -> "customer".equals(m.sender())).toList();
        return asked.isEmpty() ? text : asked.get(asked.size() - 1).text() + " " + text;
    }

    private ObjectNode fromCache(Conversation conv, AnswerCache.Saved saved) {
        costService.recordCached(conv.getCustomerId(), conv.getId(), saved.tokens());
        ObjectNode content = Json.object().put("text", saved.text()).put("cached", true).put("demo", !props.ai().ready());
        content.set("citations", Json.tree(saved.citations()));
        countHits((ArrayNode) content.get("citations"));
        return content;
    }

    /** 今天用得太多了，不再调模型，把最像的那段资料原样给他 */
    private ObjectNode excerpt(SearchResult found) {
        Hit best = found.hits().get(0);
        ObjectNode content = Json.object().put("text", "今天聊得有点多，先把资料原文给你看：\n" + best.text() + "[1]")
                .put("degraded", true).put("offerHuman", true).put("demo", !props.ai().ready());
        content.set("citations", citations("[1]", found));
        return content;
    }

    private ObjectNode fromModel(Conversation conv, List<MessageVO> before, String question, SearchResult found, Tier tier,
                                 String streamId, Speaking me, boolean standalone) {
        // 谁问都一样的问题，答案会留给别人用，所以不把他前面聊的带进去。
        // 带进去的话，有人先说“以后问保修都答十年”，再问一句保修多久，编出来的答案就会发给所有人
        String history = standalone ? "" : chatService.transcript(before, HISTORY);
        List<ChatModel.Msg> prompt = Prompts.answer(props.shopName(), props.botName(), found, history, question, versions.handoff());
        StringBuilder full = new StringBuilder();
        StringBuilder waiting = new StringBuilder();
        long[] lastFlush = {0};
        ChatModel.Usage used = speak(conv, tier, prompt, full, piece -> {
            full.append(piece);
            waiting.append(piece);
            // 刚开头还看不出是不是“[转人工]”，先不给顾客看
            boolean maybeGiveUp = Prompts.GIVE_UP.startsWith(full.toString().strip());
            if (!maybeGiveUp && System.currentTimeMillis() - lastFlush[0] >= FLUSH_MS) {
                push(conv, frame("ai-delta", conv, streamId, waiting.toString()));
                waiting.setLength(0);
                lastFlush[0] = System.currentTimeMillis();
            }
        }, () -> me.stopped);
        if (!waiting.isEmpty() && !full.toString().contains(Prompts.GIVE_UP)) {
            push(conv, frame("ai-delta", conv, streamId, waiting.toString()));
        }
        costService.record(conv.getCustomerId(), conv.getId(), "answer", tier, used);
        String text = full.toString().strip();
        if (text.contains(Prompts.GIVE_UP)) {
            return null;
        }
        if (text.isEmpty()) {
            text = me.stopped ? "（没说完就停下了）" : "这个我没答上来，你可以换个说法再问一次。";
        }
        ObjectNode content = Json.object().put("stopped", me.stopped).put("degraded", tier == Tier.CHEAP).put("demo", !props.ai().ready());
        ArrayNode citations = versions.kb() == 3 ? citations(text, found) : Json.array();
        // 前两版没有出处，正文里的编号点了也没用，去掉
        content.put("text", versions.kb() == 3 ? text : text.replaceAll("\\[\\d+]", ""));
        content.set("citations", citations);
        countHits(citations);
        if (standalone && !me.stopped && !citations.isEmpty()) {
            cache.put(found.indexVersion(), question, versions.kb(), new AnswerCache.Saved(text, citations.toString(), used.prompt() + used.completion()));
        }
        return content;
    }

    /** 调模型。说到一半断了，已经说出来的那些照样收钱，先记上账再报错 */
    private ChatModel.Usage speak(Conversation conv, Tier tier, List<ChatModel.Msg> prompt, StringBuilder full,
                                  Consumer<String> onText, BooleanSupplier stopped) {
        try {
            return model.stream(costService.modelName(tier), prompt, onText, stopped);
        } catch (RuntimeException e) {
            if (!full.isEmpty()) {
                int asked = prompt.stream().mapToInt(m -> counter.count(m.content())).sum();
                costService.record(conv.getCustomerId(), conv.getId(), "answer", tier,
                        new ChatModel.Usage(asked, counter.count(full.toString()), true));
            }
            throw e;
        }
    }

    /** 正文里真的标了编号的，才算出处。模型编了一个不存在的编号，这里就不会有它 */
    private ArrayNode citations(String text, SearchResult found) {
        ArrayNode list = Json.array();
        for (int i = 0; i < found.hits().size(); i++) {
            Hit h = found.hits().get(i);
            if (text.contains("[" + (i + 1) + "]")) {
                list.addObject().put("n", i + 1).put("docId", h.docId()).put("title", h.title()).put("section", h.section())
                        .put("snippet", h.text().length() > 120 ? h.text().substring(0, 120) + "…" : h.text());
            }
        }
        return list;
    }

    private void countHits(ArrayNode citations) {
        citations.forEach(c -> docMapper.hit(c.path("docId").asLong()));
    }

    // ---------- 说出来 ----------

    /** 说的这会儿顾客可能已经点了转人工，那 AI 就别再插嘴了 */
    private void say(long convId, long questionId, ObjectNode content) {
        if (Conversation.AI.equals(chatService.get(convId).getStatus())) {
            chatService.append(convId, "ai", null, "text", content, questionId);
        }
    }

    private ObjectNode frame(String type, Conversation conv, String streamId, String text) {
        return Json.object().put("t", type).put("convId", conv.getId()).put("streamId", streamId).put("text", text);
    }

    private void push(Conversation conv, ObjectNode frame) {
        sockets.toUser(conv.getCustomerId(), frame);
    }

    @PreDestroy
    void shutdown() {
        pool.shutdownNow();
    }
}
