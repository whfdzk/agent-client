package com.chenqian.desk.ticket;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.ai.ChatModel;
import com.chenqian.desk.ai.Prompts;
import com.chenqian.desk.auth.LoginUser;
import com.chenqian.desk.chat.ChatController;
import com.chenqian.desk.chat.ChatService;
import com.chenqian.desk.chat.ConvVO;
import com.chenqian.desk.chat.Conversation;
import com.chenqian.desk.chat.ConversationMapper;
import com.chenqian.desk.chat.MessageVO;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.common.PageData;
import com.chenqian.desk.common.R;
import com.chenqian.desk.config.AppProps;
import com.chenqian.desk.config.Settings;
import com.chenqian.desk.cost.CostService;
import com.chenqian.desk.cost.Tier;
import com.chenqian.desk.kb.Retriever;
import com.chenqian.desk.kb.SearchResult;
import com.chenqian.desk.kb.SearchResult.Hit;
import com.chenqian.desk.learn.LearnService;
import com.chenqian.desk.shop.OrderService;
import com.chenqian.desk.shop.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 客服工作台 */
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final TicketService ticketService;
    private final TicketMapper ticketMapper;
    private final RefundService refundService;
    private final ChatService chatService;
    private final ConversationMapper convMapper;
    private final OrderService orderService;
    private final LearnService learnService;
    private final Retriever retriever;
    private final ChatModel model;
    private final CostService costService;
    private final AppProps props;
    private final Settings settings;

    public record Desk(List<TicketVO> waiting, List<ConvVO> mine, long doneToday, double avgMinutes) {}

    public record TextReq(String text) {}

    public record DoneReq(String resolution, boolean learn) {}

    public record NoteReq(String note) {}

    public record Cite(int n, long docId, String title, String section, String snippet) {}

    public record Suggestion(boolean demo, String text, List<Cite> citations) {}

    // ---------- 工作台 ----------

    @GetMapping("/desk")
    public R<Desk> desk(LoginUser me) {
        List<ConvVO> mine = convMapper.selectList(Wrappers.<Conversation>lambdaQuery().eq(Conversation::getAgentId, me.userId())
                .eq(Conversation::getStatus, Conversation.HUMAN).orderByDesc(Conversation::getLastAt)).stream().map(chatService::vo).toList();
        return R.ok(new Desk(ticketService.waiting(), mine, ticketMapper.doneToday(me.userId()), ticketMapper.averageMinutes(me.userId())));
    }

    @GetMapping("/convs/{convId}")
    public R<Map<String, Object>> conv(@PathVariable long convId) {
        Conversation c = chatService.get(convId);
        Map<String, Object> map = new HashMap<>();
        map.put("conv", chatService.vo(c));
        map.put("messages", chatService.all(convId));
        map.put("ticket", c.getTicketId() == null ? null : ticketService.vo(ticketService.get(c.getTicketId())));
        map.put("orders", orderService.ofUser(c.getCustomerId()));
        return R.ok(map);
    }

    @PostMapping("/convs/{convId}/send")
    public R<MessageVO> send(LoginUser me, @PathVariable long convId, @RequestBody TextReq req) {
        Conversation c = chatService.get(convId);
        if (!Conversation.HUMAN.equals(c.getStatus()) || c.getAgentId() != me.userId()) {
            throw new BizException("先接单才能回复");
        }
        String text = ChatController.checkText(req.text());
        return R.ok(chatService.append(convId, "agent", me.userId(), "text", Json.object().put("text", text), null));
    }

    // ---------- AI 建议 ----------

    /** 只写给客服看，不会自己发出去 */
    @PostMapping("/convs/{convId}/suggest")
    public R<Suggestion> suggest(LoginUser me, @PathVariable long convId) {
        Conversation c = chatService.get(convId);
        List<MessageVO> messages = chatService.all(convId);
        String asked = messages.stream().filter(m -> "customer".equals(m.sender())).reduce((a, b) -> b).map(MessageVO::text).orElse("");
        SearchResult found = retriever.search(3, asked);
        // 资料不够就不给它看，免得照着一段不相干的写。客服想看搜到了什么，右边有“查资料”
        List<Hit> hits = found.enough() >= settings.number(Settings.ENOUGH) ? found.hits() : List.of();
        List<OrderVO> orders = orderService.ofUser(c.getCustomerId()).stream().limit(3).toList();
        String orderText = orders.stream().map(o -> o.productName() + " " + o.orderNo() + " " + o.statusText() + " " + o.expressStep())
                .collect(Collectors.joining("\n"));
        StringBuilder text = new StringBuilder();
        ChatModel.Usage used = model.stream(costService.modelName(Tier.MAIN),
                Prompts.suggest(props.shopName(), hits, chatService.transcript(messages, 12), orderText), text::append, () -> false);
        costService.record(me.userId(), convId, "suggest", Tier.MAIN, used);
        List<Cite> citations = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) {
            Hit h = hits.get(i);
            if (text.indexOf("[" + (i + 1) + "]") >= 0) {
                citations.add(new Cite(i + 1, h.docId(), h.title(), h.section(), h.text()));
            }
        }
        // 编号是给客服核对用的，发给顾客的话里不该有
        return R.ok(new Suggestion(!props.ai().ready(), text.toString().replaceAll("\\[\\d+]", "").strip(), citations));
    }

    @GetMapping("/search")
    public R<List<Hit>> search(@RequestParam(defaultValue = "") String q) {
        return R.ok(q.isBlank() ? List.of() : retriever.search(3, q).hits());
    }

    // ---------- 工单 ----------

    @GetMapping("/tickets")
    public R<PageData<TicketVO>> tickets(LoginUser me, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
                                         @RequestParam(required = false) String status, @RequestParam(required = false) String risk,
                                         @RequestParam(required = false) String q, @RequestParam(defaultValue = "false") boolean mine) {
        return R.ok(ticketService.page(page, size, status, risk, q, mine ? me.userId() : null));
    }

    @GetMapping("/tickets/{id}")
    public R<Map<String, Object>> ticket(@PathVariable long id) {
        Ticket t = ticketService.get(id);
        return R.ok(Map.of("ticket", ticketService.vo(t), "logs", ticketService.logs(id),
                "messages", t.getConvId() == null ? List.of() : chatService.all(t.getConvId())));
    }

    @PostMapping("/tickets/{id}/take")
    public R<TicketVO> take(LoginUser me, @PathVariable long id) {
        return R.ok(ticketService.take(me, id));
    }

    @PostMapping("/tickets/{id}/done")
    public R<Map<String, Object>> done(LoginUser me, @PathVariable long id, @RequestBody DoneReq req) {
        TicketVO vo = ticketService.finish(me, id, req.resolution());
        Map<String, Object> map = new HashMap<>();
        map.put("ticket", vo);
        map.put("draftId", req.learn() ? learnService.learn(ticketService.get(id), req.resolution(), me.userId()) : null);
        return R.ok(map);
    }

    @PostMapping("/tickets/{id}/back")
    public R<TicketVO> back(LoginUser me, @PathVariable long id) {
        return R.ok(ticketService.back(me, id));
    }

    @PostMapping("/refunds/{id}/approve")
    public R<TicketVO> approve(LoginUser me, @PathVariable long id, @RequestBody NoteReq req) {
        return R.ok(refundService.handle(me, id, true, req.note()));
    }

    @PostMapping("/refunds/{id}/reject")
    public R<TicketVO> reject(LoginUser me, @PathVariable long id, @RequestBody NoteReq req) {
        return R.ok(refundService.handle(me, id, false, req.note()));
    }
}
