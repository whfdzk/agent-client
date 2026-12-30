package com.chenqian.desk.ticket;

import com.chenqian.desk.ai.ChatModel;
import com.chenqian.desk.ai.Prompts;
import com.chenqian.desk.chat.ChatService;
import com.chenqian.desk.chat.Conversation;
import com.chenqian.desk.chat.ConversationMapper;
import com.chenqian.desk.chat.MessageVO;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.config.Versions;
import com.chenqian.desk.cost.CostService;
import com.chenqian.desk.cost.Tier;
import com.chenqian.desk.risk.HandoffJudge.Decision;
import com.chenqian.desk.shop.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;

/**
 * 转给人工。第三版会带上前情：最后问的什么、AI 试过哪些回答、他有哪些订单、建议先问什么。
 * 前两版没有，客服接起来只能说“您好，请问有什么可以帮您”，顾客得从头再讲一遍。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HandoffService {

    /** 不同的事，客服第一句该问什么 */
    private static final Map<String, String> HINTS = Map.of(
            "安全", "先确认人有没有事、电断了没有，再问经过。让他拍照留着东西，别再通电。",
            "投诉", "先道歉、听他说完，别急着解释。要赔偿的，问清楚损失和凭证，交给主管定。",
            "退款", "先核对订单和金额，再看是没到账还是金额不对。",
            "售后", "问清楚型号、买了多久、什么时候出的问题。涉及账号的，先核实身份。",
            "咨询", "AI 没答上来的问题，答完记得勾“教给 AI”。");

    private final ConversationMapper convMapper;
    private final ChatService chatService;
    private final TicketService ticketService;
    private final TicketMapper ticketMapper;
    private final OrderService orderService;
    private final ChatModel model;
    private final CostService costService;
    private final Versions versions;
    private final TransactionTemplate tx;

    /** question 是触发转人工的那句话，顾客自己点按钮的时候是空的 */
    public void transfer(Conversation conv, String question, Decision d) {
        List<MessageVO> messages = chatService.all(conv.getId());
        String asked = question.isBlank() ? lastQuestion(messages) : question;
        ObjectNode handoff = versions.handoff() == 3 ? handoff(conv, messages, asked, d) : null;
        // 三步放在一个事务里。不然建工单那步出错，对话停在“等客服”却没有工单，客服看不到，顾客也开不了新的
        Ticket t = tx.execute(s -> {
            if (convMapper.toWaiting(conv.getId()) == 0) {
                return null;
            }
            Ticket made = ticketService.create(conv.getId(), conv.getCustomerId(), asked.isBlank() ? "顾客要转人工" : asked,
                    d.category(), d.risk(), d.reason(), handoff);
            convMapper.setTicket(conv.getId(), made.getId());
            return made;
        });
        if (t == null) {
            return; // 已经转过了
        }
        chatService.system(conv.getId(), "high".equals(d.risk())
                ? "这件事要紧，马上给你转人工。如果是电器冒烟、漏电，先拔掉插头，离远一点。"
                : "这个问题转给人工客服了。" + (handoff == null ? "" : "前面聊的他都看得到，不用再说一遍。"));
        chatService.pushConv(conv.getId());
        ticketService.push(t.getId(), "new");
        if (handoff != null && !messages.isEmpty()) {
            addSummary(conv, t, messages, handoff);
        }
    }

    private String lastQuestion(List<MessageVO> messages) {
        return messages.stream().filter(m -> "customer".equals(m.sender())).reduce((a, b) -> b).map(MessageVO::text).orElse("");
    }

    private ObjectNode handoff(Conversation conv, List<MessageVO> messages, String asked, Decision d) {
        ObjectNode h = Json.object().put("question", asked).put("summary", "").put("hint", HINTS.getOrDefault(d.category(), ""));
        ArrayNode tried = h.putArray("tried");
        String q = "";
        for (MessageVO m : messages) {
            if ("customer".equals(m.sender())) {
                q = m.text();
            } else if ("ai".equals(m.sender()) && !q.isEmpty()) {
                tried.addObject().put("q", q).put("a", m.text()).put("feedback", m.feedback());
                q = "";
            }
        }
        ArrayNode orders = h.putArray("orders");
        orderService.ofUser(conv.getCustomerId()).stream().limit(3).forEach(o -> orders.add(Json.tree(Json.write(o))));
        return h;
    }

    /** 小结让模型写，要等一会儿。工单先建好让客服能接，小结写完再补上；写不出来也不影响接单 */
    private void addSummary(Conversation conv, Ticket t, List<MessageVO> messages, ObjectNode handoff) {
        try {
            StringBuilder text = new StringBuilder();
            ChatModel.Usage used = model.stream(costService.modelName(Tier.CHEAP),
                    Prompts.summary(chatService.transcript(messages, 30)), text::append, () -> false);
            costService.record(conv.getCustomerId(), conv.getId(), "summary", Tier.CHEAP, used);
            handoff.put("summary", text.toString().strip());
            ticketMapper.setHandoff(t.getId(), handoff.toString());
            ticketService.push(t.getId(), "update");
        } catch (RuntimeException e) {
            log.warn("前情小结没写出来，工单 {}：{}", t.getId(), e.getMessage());
        }
    }
}
