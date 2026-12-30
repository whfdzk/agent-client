package com.chenqian.desk.chat;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.auth.LoginUser;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.common.R;
import com.chenqian.desk.config.Settings;
import com.chenqian.desk.kb.Doc;
import com.chenqian.desk.kb.DocService;
import com.chenqian.desk.kb.DocVO;
import com.chenqian.desk.risk.HandoffJudge.Decision;
import com.chenqian.desk.shop.OrderService;
import com.chenqian.desk.shop.OrderVO;
import com.chenqian.desk.ticket.HandoffService;
import com.chenqian.desk.ticket.RefundService;
import com.chenqian.desk.ticket.TicketService;
import com.chenqian.desk.ticket.TicketVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 顾客用的接口 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {

    private static final int MAX_TEXT = 500;

    private final ChatService chatService;
    private final AnswerService answerService;
    private final HandoffService handoffService;
    private final RefundService refundService;
    private final TicketService ticketService;
    private final OrderService orderService;
    private final DocService docService;
    private final ConversationMapper convMapper;
    private final MessageMapper messageMapper;
    private final Settings settings;

    public record Opened(ConvVO conv, List<MessageVO> messages) {}

    public record SendReq(long convId, String text) {}

    public record StopReq(String streamId) {}

    public record ConvReq(long convId) {}

    public record FeedbackReq(long messageId, int value) {}

    public record RateReq(long convId, int rating) {}

    public record RefundReq(long orderId, String reason, Long messageId) {}

    // ---------- 聊天 ----------

    @GetMapping("/chat/current")
    public R<Opened> current(LoginUser me) {
        return R.ok(open(chatService.current(me.userId())));
    }

    @PostMapping("/chat/new")
    public R<Opened> startNew(LoginUser me) {
        long old = chatService.current(me.userId()).getId();
        Conversation now = chatService.startNew(me.userId());
        if (now.getId() != old) {
            answerService.quiet(old);
        }
        return R.ok(open(now));
    }

    private Opened open(Conversation c) {
        return new Opened(chatService.vo(c), chatService.latest(c.getId()));
    }

    @GetMapping("/chat/{convId}")
    public R<ConvVO> conv(LoginUser me, @PathVariable long convId) {
        return R.ok(chatService.vo(chatService.mustBeMine(me.userId(), convId)));
    }

    @GetMapping("/chat/{convId}/messages")
    public R<List<MessageVO>> messages(LoginUser me, @PathVariable long convId, @RequestParam(required = false) Long before,
                                       @RequestParam(required = false) Long after) {
        chatService.mustBeMine(me.userId(), convId);
        return R.ok(chatService.page(convId, before, after));
    }

    @GetMapping("/chat/history")
    public R<List<ConvVO>> history(LoginUser me) {
        return R.ok(chatService.history(me.userId()));
    }

    @PostMapping("/chat/send")
    public R<MessageVO> send(LoginUser me, @RequestBody SendReq req) {
        Conversation c = chatService.mustBeMine(me.userId(), req.convId());
        if (Conversation.CLOSED.equals(c.getStatus())) {
            throw new BizException("这次咨询已经结束了，重新开始一次吧");
        }
        String text = checkText(req.text());
        MessageVO m = chatService.append(c.getId(), "customer", me.userId(), "text", Json.object().put("text", text), null);
        if (Conversation.AI.equals(c.getStatus())) {
            answerService.ask(c, m);
        }
        return R.ok(m);
    }

    public static String checkText(String text) {
        String t = text == null ? "" : text.strip();
        if (t.isEmpty() || t.length() > MAX_TEXT) {
            throw new BizException("要 1 到 " + MAX_TEXT + " 个字");
        }
        return t;
    }

    @PostMapping("/chat/stop")
    public R<Void> stop(LoginUser me, @RequestBody StopReq req) {
        answerService.stop(me.userId(), req.streamId() == null ? "" : req.streamId());
        return R.ok();
    }

    /** 顾客自己要转，不用说理由，也不拦着 */
    @PostMapping("/chat/transfer")
    public R<ConvVO> transfer(LoginUser me, @RequestBody ConvReq req) {
        Conversation c = chatService.mustBeMine(me.userId(), req.convId());
        if (Conversation.CLOSED.equals(c.getStatus())) {
            throw new BizException("这次咨询已经结束了");
        }
        answerService.quiet(c.getId());
        handoffService.transfer(c, "", new Decision(true, false, "low", "咨询", "顾客自己要转"));
        return R.ok(chatService.vo(chatService.get(c.getId())));
    }

    /** 点了没用，再看上一条是不是也没用。连着几次都没用，就主动问要不要转人工，别等他发火 */
    @PostMapping("/chat/feedback")
    public R<Void> feedback(LoginUser me, @RequestBody FeedbackReq req) {
        Message m = messageMapper.selectById(req.messageId());
        if (m == null || !"ai".equals(m.getSender())) {
            throw new BizException("只能评价 AI 的回答");
        }
        Conversation c = chatService.mustBeMine(me.userId(), m.getConvId());
        Message patch = new Message();
        patch.setId(m.getId());
        patch.setFeedback(Integer.signum(req.value()));
        messageMapper.updateById(patch);
        if (req.value() < 0 && Conversation.AI.equals(c.getStatus()) && badInRow(c.getId()) == settings.integer(Settings.BAD_LIMIT)) {
            chatService.offerHuman(c.getId(), "看来我没帮上忙。要不要转给人工客服？前面聊的他都看得到，不用再说一遍。");
        }
        return R.ok();
    }

    private int badInRow(long convId) {
        int n = 0;
        for (Message m : messageMapper.selectList(Wrappers.<Message>lambdaQuery().eq(Message::getConvId, convId)
                .eq(Message::getSender, "ai").isNotNull(Message::getQuestionId).orderByDesc(Message::getId).last("LIMIT 10"))) {
            if (m.getFeedback() >= 0) {
                break;
            }
            n++;
        }
        return n;
    }

    @PostMapping("/chat/rate")
    public R<Void> rate(LoginUser me, @RequestBody RateReq req) {
        Conversation c = chatService.mustBeMine(me.userId(), req.convId());
        if (!Conversation.CLOSED.equals(c.getStatus()) || req.rating() < 1 || req.rating() > 5) {
            throw new BizException("结束以后才能打分，1 到 5 分");
        }
        Conversation patch = new Conversation();
        patch.setId(c.getId());
        patch.setRating(req.rating());
        convMapper.updateById(patch);
        return R.ok();
    }

    // ---------- 订单、退款、工单、原文 ----------

    @GetMapping("/orders")
    public R<List<OrderVO>> orders(LoginUser me) {
        return R.ok(orderService.ofUser(me.userId()));
    }

    @PostMapping("/refunds")
    public R<Map<String, Object>> refund(LoginUser me, @RequestBody RefundReq req) {
        return R.ok(refundService.submit(me, req.orderId(), req.reason(), req.messageId()));
    }

    @GetMapping("/tickets")
    public R<Map<String, List<TicketVO>>> tickets(LoginUser me) {
        return R.ok(Map.of("list", ticketService.ofCustomer(me.userId())));
    }

    @GetMapping("/tickets/{id}")
    public R<Map<String, Object>> ticket(LoginUser me, @PathVariable long id) {
        return R.ok(ticketService.detailForCustomer(me.userId(), id));
    }

    @GetMapping("/docs/{id}")
    public R<DocVO> doc(@PathVariable long id) {
        Doc d = docService.get(id);
        if (!Doc.PUBLISHED.equals(d.getStatus())) {
            throw new BizException(404, "这篇资料已经更新，换成新的了");
        }
        return R.ok(docService.vo(d));
    }
}
