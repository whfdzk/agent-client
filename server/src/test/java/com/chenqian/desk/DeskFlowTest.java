package com.chenqian.desk;

import com.chenqian.desk.auth.LoginUser;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.config.Settings;
import com.chenqian.desk.config.Versions;
import com.chenqian.desk.cost.AnswerCache;
import com.chenqian.desk.cost.CostService;
import com.chenqian.desk.cost.Tier;
import com.chenqian.desk.cost.UsageMapper;
import com.chenqian.desk.ai.ChatModel;
import com.chenqian.desk.chat.AnswerService;
import com.chenqian.desk.chat.ChatService;
import com.chenqian.desk.chat.Conversation;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.config.AppProps;
import com.chenqian.desk.kb.Doc;
import com.chenqian.desk.kb.DocService;
import com.chenqian.desk.kb.KbIndex;
import com.chenqian.desk.kb.Retriever;
import com.chenqian.desk.risk.RiskService;
import com.chenqian.desk.ticket.RefundService;
import com.chenqian.desk.ticket.TicketService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/** 抢单、退款、知识库新旧替换、记账。要连着真的 MySQL 和 Redis 跑，并且导入过测试数据 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.port=0")
class DeskFlowTest {

    private static final long USER = 990001;
    private static final long ORDER = 990001;
    private static final LoginUser ME = new LoginUser(USER, "测试", "customer");

    @Autowired TicketService ticketService;
    @Autowired RefundService refundService;
    @Autowired DocService docService;
    @Autowired Retriever retriever;
    @Autowired KbIndex index;
    @Autowired RiskService riskService;
    @Autowired CostService costService;
    @Autowired AnswerCache answerCache;
    @Autowired UsageMapper usageMapper;
    @Autowired ChatService chatService;
    @Autowired AnswerService answerService;
    @MockitoSpyBean ChatModel model;
    @Autowired Settings settings;
    @Autowired Versions versions;
    @Autowired JdbcTemplate jdbc;
    @Autowired StringRedisTemplate redis;

    private final List<Long> docs = new ArrayList<>();

    @BeforeEach
    void prepare() {
        clean();
        jdbc.update("INSERT INTO kf_user (id, username, password_hash, nickname) VALUES (?, 't990001', '!', '测试')", USER);
        jdbc.update("""
                INSERT INTO kf_order (id, order_no, user_id, product_id, amount, status, paid_at, shipped_at)
                VALUES (?, 'T990001', ?, 1, 199, 'shipped', NOW(), NOW())""", ORDER, USER);
    }

    @AfterEach
    void clean() {
        docs.forEach(id -> {
            if (Doc.PUBLISHED.equals(docService.get(id).getStatus())) {
                docService.obsolete(id, null, 1);
            }
            jdbc.update("DELETE FROM kf_doc WHERE id = ?", id);
        });
        docs.clear();
        jdbc.update("DELETE FROM kf_ticket_log WHERE ticket_id IN (SELECT id FROM kf_ticket WHERE customer_id = ?)", USER);
        jdbc.update("DELETE FROM kf_ticket WHERE customer_id = ?", USER);
        jdbc.update("DELETE FROM kf_refund WHERE user_id = ?", USER);
        jdbc.update("DELETE FROM kf_order WHERE user_id = ?", USER);
        jdbc.update("DELETE FROM kf_usage WHERE user_id = ?", USER);
        jdbc.update("DELETE FROM kf_message WHERE conv_id IN (SELECT id FROM kf_conversation WHERE customer_id = ?)", USER);
        jdbc.update("DELETE FROM kf_conversation WHERE customer_id = ?", USER);
        jdbc.update("DELETE FROM kf_user WHERE id = ?", USER);
        redis.delete("kf:tokens:" + LocalDate.now() + ":" + USER);
        Versions.KEYS.forEach(k -> versions.set(k, 3));
    }

    /** 十个线程一起做同一件事，返回成功了几次 */
    private int successes(Callable<Object> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            tasks.add(() -> {
                try {
                    return task.call();
                } catch (BizException e) {
                    return null;
                }
            });
        }
        int n = 0;
        try {
            for (Future<Object> f : pool.invokeAll(tasks)) {
                n += f.get() == null ? 0 : 1;
            }
        } finally {
            pool.shutdown();
        }
        return n;
    }

    @Test
    void 十个客服抢一张工单_只有一个抢到() throws Exception {
        long id = ticketService.create(null, USER, "测试", "咨询", "low", "测试", null).getId();
        assertEquals(1, successes(() -> ticketService.take(new LoginUser(11, "小何", "agent"), id)));
    }

    @Test
    void 退款点十次只建一张申请_拒绝以后还能再申请_同意以后不能() throws Exception {
        assertEquals(1, successes(() -> refundService.submit(ME, ORDER, "不想要了", null)));
        LoginUser agent = new LoginUser(11, "小何", "agent");
        Map<String, Object> r = jdbc.queryForMap("SELECT id, ticket_id FROM kf_refund WHERE user_id = ?", USER);
        ticketService.take(agent, (Long) r.get("ticket_id"));
        refundService.handle(agent, (Long) r.get("id"), false, "已经用过了");
        assertEquals("shipped", jdbc.queryForObject("SELECT status FROM kf_order WHERE id = ?", String.class, ORDER));

        Map<String, Object> again = refundService.submit(ME, ORDER, "质量有问题", null);
        ticketService.take(agent, (Long) again.get("ticketId"));
        assertEquals(1, successes(() -> refundService.handle(agent, (Long) again.get("refundId"), true, "")));
        assertEquals("refunded", jdbc.queryForObject("SELECT status FROM kf_order WHERE id = ?", String.class, ORDER));
        assertEquals(0, successes(() -> refundService.submit(ME, ORDER, "再退一次", null)));
    }

    @Test
    void 新文章替掉旧的_旧的马上搜不到() {
        Doc old = docService.create(new DocService.Edit("刻字服务", "其他", null, "## 刻字\n刻字要加 30 元。", null), Doc.PUBLISHED, "manual", null);
        docs.add(old.getId());
        assertEquals(old.getId(), retriever.search(3, "刻字多少钱").hits().get(0).docId());
        Doc draft = docService.create(new DocService.Edit("刻字服务", "其他", null, "## 刻字\n刻字现在免费。", null), Doc.DRAFT, "ticket", null);
        docs.add(draft.getId());
        assertEquals(old.getId(), retriever.search(3, "刻字多少钱").hits().get(0).docId()); // 没审过的不算数
        docService.publish(draft.getId(), new DocService.Edit("刻字服务", "其他", null, "## 刻字\n刻字现在免费。", List.of(old.getId())), 1);
        assertEquals(draft.getId(), retriever.search(3, "刻字多少钱").hits().get(0).docId());
        assertTrue(retriever.search(3, "刻字多少钱").hits().stream().noneMatch(h -> h.docId() == old.getId()));
        assertEquals(draft.getId(), docService.get(old.getId()).getReplacedBy());
    }

    @Test
    void 审核到一半出错_新旧都保持原样() {
        DocService.Edit edit = new DocService.Edit("刻字服务", "其他", null, "## 刻字\n刻字要加 30 元。", null);
        Doc old = docService.create(edit, Doc.PUBLISHED, "manual", null);
        Doc gone = docService.create(edit, Doc.OBSOLETE, "manual", null); // 别人刚作废的，再作废一次会报错
        Doc draft = docService.create(edit, Doc.DRAFT, "ticket", null);
        docs.addAll(List.of(old.getId(), gone.getId(), draft.getId()));
        assertThrows(BizException.class, () -> docService.publish(draft.getId(),
                new DocService.Edit("刻字服务", "其他", null, "## 刻字\n刻字现在免费。", List.of(old.getId(), gone.getId())), 1));
        assertEquals(Doc.DRAFT, docService.get(draft.getId()).getStatus());
        assertEquals(Doc.PUBLISHED, docService.get(old.getId()).getStatus());
        assertEquals(old.getId(), retriever.search(3, "刻字多少钱").hits().get(0).docId());
        assertTrue(retriever.search(3, "刻字多少钱").hits().stream().noneMatch(h -> h.docId() == draft.getId()));
    }

    @Test
    void 高风险的规则排在前面_加号要同时出现() {
        assertTrue(riskService.check("坏了，还冒烟").high());
        assertNull(riskService.check("今天天气不错"));
        assertTrue(riskService.check("退款怎么还没到账").high());
    }

    @Test
    void 用得多了换便宜的_再多就不调模型() {
        assertEquals(Tier.MAIN, costService.enter(USER).tier());
        costService.record(USER, null, "answer", Tier.MAIN, new ChatModel.Usage(settings.integer(Settings.SOFT_TOKENS), 0, true));
        assertEquals(Tier.CHEAP, costService.enter(USER).tier());
        costService.record(USER, null, "answer", Tier.CHEAP, new ChatModel.Usage(settings.integer(Settings.HARD_TOKENS), 0, true));
        assertEquals(Tier.NONE, costService.enter(USER).tier());
        versions.set("cost", 1);
        assertEquals(Tier.MAIN, costService.enter(USER).tier());
    }

    @Test
    void 全店花到上限先换便宜的_到两倍谁都不调模型() {
        String key = "kf:tokens:" + LocalDate.now() + ":shop";
        String before = redis.opsForValue().get(key);
        long limit = (long) settings.number(Settings.SHOP_TOKENS);
        try {
            redis.opsForValue().set(key, String.valueOf(limit));
            assertEquals(Tier.CHEAP, costService.tierOf(USER));
            redis.opsForValue().set(key, String.valueOf(limit * 2));
            assertEquals(Tier.NONE, costService.tierOf(USER));
        } finally {
            if (before == null) {
                redis.delete(key);
            } else {
                redis.opsForValue().set(key, before);
            }
        }
    }

    @Test
    void 只跟自己有关的问题不用现成答案_文章改了旧答案就作废() {
        assertFalse(answerCache.usable("我的订单什么时候到"));
        assertFalse(answerCache.usable("这个能退吗"));
        assertTrue(answerCache.usable("怎么开发票"));
        answerCache.put(index.snapshot().version(), "怎么开发票", 3, new AnswerCache.Saved("答案", "[]", 10));
        assertNotNull(answerCache.get("请问怎么开发票呀？", 3));
        docs.add(docService.create(new DocService.Edit("测试", "其他", null, "测试", null), Doc.PUBLISHED, "manual", null).getId());
        assertNull(answerCache.get("怎么开发票", 3));
    }

    @Test
    void 正答着文章改了_这次的答案不留给别人用() throws Exception {
        String question = "空气炸锅的炸篮怎么清洗";
        doAnswer(call -> {
            docs.add(docService.create(new DocService.Edit("测试", "其他", null, "测试", null), Doc.PUBLISHED, "manual", null).getId());
            return call.callRealMethod();
        }).when(model).stream(any(), any(), any(), any());
        Conversation c = chatService.current(USER);
        answerService.ask(c, chatService.append(c.getId(), "customer", USER, "text", Json.object().put("text", question), null));
        for (int i = 0; i < 100 && chatService.latest(c.getId()).size() < 2; i++) {
            Thread.sleep(100);
        }
        assertEquals(2, chatService.latest(c.getId()).size());
        assertNull(answerCache.get(question, 3));
    }

    @Test
    void 没填便宜模型_账按主力的记() {
        AppProps props = new AppProps("店", "小满", Map.of(), null, new AppProps.Ai("http://127.0.0.1", "主力", "k", "", ""));
        CostService real = new CostService(versions, settings, usageMapper, redis, props);
        real.record(USER, null, "answer", Tier.CHEAP, new ChatModel.Usage(1000, 1000, false));
        Map<String, Object> row = jdbc.queryForMap("SELECT tier, model, cost FROM kf_usage WHERE user_id = ?", USER);
        assertEquals("主力", row.get("model"));
        assertEquals("main", row.get("tier"));
        assertEquals(real.cost(Tier.MAIN, 1000, 1000), row.get("cost"));
    }
}
