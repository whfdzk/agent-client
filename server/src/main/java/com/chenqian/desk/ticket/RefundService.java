package com.chenqian.desk.ticket;

import com.chenqian.desk.auth.LoginUser;
import com.chenqian.desk.chat.ChatService;
import com.chenqian.desk.chat.Message;
import com.chenqian.desk.chat.MessageMapper;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.shop.Order;
import com.chenqian.desk.shop.OrderMapper;
import com.chenqian.desk.shop.OrderService;
import com.chenqian.desk.shop.OrderVO;
import com.chenqian.desk.shop.Refund;
import com.chenqian.desk.shop.RefundMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.node.ObjectNode;

import java.util.Map;

/** 退款申请：顾客提交，客服同意或拒绝。这里没有一步是 AI 能自己做的 */
@Service
@RequiredArgsConstructor
public class RefundService {

    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final RefundMapper refundMapper;
    private final TicketService ticketService;
    private final TicketMapper ticketMapper;
    private final ChatService chatService;
    private final MessageMapper messageMapper;
    private final TransactionTemplate tx;

    // ---------- 顾客提交 ----------

    public Map<String, Object> submit(LoginUser me, long orderId, String reason, Long messageId) {
        Order order = orderService.mustBeMine(me.userId(), orderId);
        String why = reason == null ? "" : reason.strip();
        if (why.isEmpty() || why.length() > 200) {
            throw new BizException("写一下为什么退，1 到 200 个字");
        }
        Message card = card(me, messageId);
        OrderVO vo = orderService.vo(order);
        Refund r = tx.execute(s -> save(me, order, vo, why, card));
        if (card != null) {
            updateCard(card, vo, why, r);
        }
        ticketService.push(r.getTicketId(), "new");
        return Map.of("refundId", r.getId(), "ticketId", r.getTicketId());
    }

    private Refund save(LoginUser me, Order order, OrderVO vo, String why, Message card) {
        if (orderMapper.startRefund(order.getId()) == 0) {
            throw new BizException("这个订单已经在退款，或者退过了");
        }
        Ticket t = ticketService.create(card == null ? null : card.getConvId(), me.userId(),
                "退款：" + vo.productName() + " " + vo.orderNo(), "退款", "mid", "顾客申请退款", null);
        Refund r = new Refund();
        r.setOrderId(order.getId());
        r.setOpenOrder(order.getId());
        r.setUserId(me.userId());
        r.setAmount(order.getAmount()); // 金额从订单里来，不从顾客或 AI 说的话里来
        r.setReason(why);
        r.setStatus("pending");
        r.setTicketId(t.getId());
        try {
            refundMapper.insert(r);
        } catch (DuplicateKeyException e) {
            throw new BizException("这个订单已经申请过退款了");
        }
        return r;
    }

    /** 从聊天里的申请单提交的，提交完要把那张单子改成“处理中” */
    private Message card(LoginUser me, Long messageId) {
        if (messageId == null) {
            return null;
        }
        Message m = messageMapper.selectById(messageId);
        if (m == null || !"refund".equals(m.getType())) {
            throw new BizException("没有这张申请单");
        }
        chatService.mustBeMine(me.userId(), m.getConvId());
        return m;
    }

    private void updateCard(Message card, OrderVO order, String reason, Refund r) {
        ObjectNode content = (ObjectNode) Json.tree(card.getContent());
        content.set("order", Json.tree(Json.write(order)));
        content.put("reason", reason).put("refundId", r.getId()).put("status", r.getStatus());
        chatService.replaceContent(card.getId(), content);
    }

    // ---------- 客服处理 ----------

    public TicketVO handle(LoginUser me, long refundId, boolean agree, String note) {
        Refund r = refundMapper.selectById(refundId);
        if (r == null) {
            throw new BizException(404, "没有这个退款申请");
        }
        String text = note == null ? "" : note.strip();
        if (!agree && text.isEmpty()) {
            throw new BizException("拒绝要写理由，顾客看得到");
        }
        Ticket t = ticketService.get(r.getTicketId());
        ticketService.mustBeMine(me, t);
        tx.executeWithoutResult(s -> {
            if (refundMapper.handle(refundId, agree ? "approved" : "rejected", me.userId(), text) == 0) {
                throw new BizException("已经处理过了");
            }
            // 真的把钱退回去，要在这里调支付平台的退款接口，用退款编号防止重复退。这里没有接
            int changed = agree ? orderMapper.finishRefund(r.getOrderId()) : orderMapper.cancelRefund(r.getOrderId());
            if (changed == 0) {
                throw new BizException("订单状态不对，刷新看看");
            }
            ticketMapper.log(t.getId(), me.nickname(), agree ? "同意退款 " + r.getAmount() + " 元" : "没有同意退款：" + text);
        });
        tellCustomer(t, r, agree, text);
        return ticketService.finish(me, t.getId(), agree ? "同意退款 " + r.getAmount() + " 元" : "拒绝退款：" + text);
    }

    private void tellCustomer(Ticket t, Refund r, boolean agree, String note) {
        if (t.getConvId() == null) {
            return;
        }
        for (var m : chatService.all(t.getConvId())) {
            if ("refund".equals(m.type()) && m.content().path("refundId").asLong(0) == r.getId()) {
                ObjectNode content = (ObjectNode) m.content();
                chatService.replaceContent(m.id(), content.put("status", agree ? "approved" : "rejected"));
            }
        }
        chatService.system(t.getConvId(), agree ? "退款 " + r.getAmount() + " 元已经同意，会原路退回" : "退款申请没有通过：" + note);
    }
}
