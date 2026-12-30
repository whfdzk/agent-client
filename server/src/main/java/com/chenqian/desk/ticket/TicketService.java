package com.chenqian.desk.ticket;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.auth.LoginUser;
import com.chenqian.desk.chat.ChatService;
import com.chenqian.desk.chat.Conversation;
import com.chenqian.desk.chat.ConversationMapper;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.common.PageData;
import com.chenqian.desk.common.Pages;
import com.chenqian.desk.common.Times;
import com.chenqian.desk.gateway.UserSockets;
import com.chenqian.desk.shop.OrderMapper;
import com.chenqian.desk.shop.OrderService;
import com.chenqian.desk.shop.OrderVO;
import com.chenqian.desk.shop.Refund;
import com.chenqian.desk.shop.RefundMapper;
import com.chenqian.desk.user.UserCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;

/** 工单：建、接、结、交还 */
@Service
@RequiredArgsConstructor
public class TicketService {

    /** 多少分钟之内要处理完。冒烟漏电的，半小时都嫌长 */
    private static final Map<String, Integer> DUE_MINUTES = Map.of("high", 30, "mid", 240, "low", 1440);

    private final TicketMapper mapper;
    private final RefundMapper refundMapper;
    private final OrderMapper orderMapper;
    private final OrderService orderService;
    private final ConversationMapper convMapper;
    private final ChatService chatService;
    private final UserCache userCache;
    private final UserSockets sockets;

    public Ticket create(Long convId, long customerId, String title, String category, String risk, String reason, ObjectNode handoff) {
        Ticket t = new Ticket();
        t.setConvId(convId);
        t.setCustomerId(customerId);
        t.setTitle(title.length() > 60 ? title.substring(0, 60) + "…" : title);
        t.setCategory(category);
        t.setRisk(risk);
        t.setReason(reason);
        t.setHandoff(handoff == null ? null : handoff.toString());
        t.setStatus(Ticket.OPEN);
        t.setDueAt(Times.now().plusMinutes(DUE_MINUTES.get(risk)));
        mapper.insert(t);
        mapper.log(t.getId(), "系统", "工单已建好，等客服来接");
        return mapper.selectById(t.getId());
    }

    // ---------- 客服 ----------

    public TicketVO take(LoginUser me, long id) {
        Ticket t = get(id);
        if (mapper.take(id, me.userId()) == 0) {
            Ticket now = get(id);
            throw new BizException(now.getAgentId() == null || now.getAgentId() == me.userId()
                    ? "这单已经在你手上，或者已经结了" : "被 " + userCache.name(now.getAgentId()) + " 接走了");
        }
        mapper.log(id, me.nickname(), "接了这张工单");
        if (chatIs(t, Conversation.WAITING)) {
            convMapper.toHuman(t.getConvId(), me.userId());
            chatService.system(t.getConvId(), me.nickname() + " 为你服务");
            chatService.pushConv(t.getConvId());
        }
        return push(id, "taken");
    }

    /** 结单。这张工单转过来的对话一起结束 */
    public TicketVO finish(LoginUser me, long id, String resolution) {
        String text = resolution == null ? "" : resolution.strip();
        if (text.isEmpty() || text.length() > 1000) {
            throw new BizException("写一下怎么解决的，1 到 1000 个字");
        }
        Refund refund = refundOf(id);
        if (refund != null && "pending".equals(refund.getStatus())) {
            throw new BizException("还有退款申请没处理，先同意或拒绝");
        }
        if (mapper.finish(id, me.userId(), text) == 0) {
            throw new BizException("只能结自己手上的工单");
        }
        mapper.log(id, me.nickname(), "已解决");
        Ticket t = get(id);
        if (chatIs(t, Conversation.HUMAN)) {
            chatService.system(t.getConvId(), "这次咨询结束了，给 " + me.nickname() + " 打个分吧");
            convMapper.close(t.getConvId());
            chatService.pushConv(t.getConvId());
        }
        return push(id, "done");
    }

    /** 误转的，还给 AI 接着答 */
    public TicketVO back(LoginUser me, long id) {
        Ticket t = get(id);
        if (t.getConvId() == null || refundOf(id) != null) {
            throw new BizException("这张工单不能交还给 AI");
        }
        if (mapper.finish(id, me.userId(), "交还给 AI") == 0) {
            throw new BizException("只能处理自己手上的工单");
        }
        mapper.log(id, me.nickname(), "交还给 AI 继续回答");
        convMapper.backToAi(t.getConvId());
        chatService.system(t.getConvId(), "这个问题 AI 就能回答，你接着问吧");
        chatService.pushConv(t.getConvId());
        return push(id, "done");
    }

    /**
     * 对话正处在这个状态，而且就是因为这张工单转过来的。
     * 同一段对话里顾客可能又提交了退款，退款单也挂着这段对话，处理退款不能顺手把人家的聊天关了。
     */
    private boolean chatIs(Ticket t, String status) {
        if (t.getConvId() == null) {
            return false;
        }
        Conversation c = chatService.get(t.getConvId());
        return status.equals(c.getStatus()) && t.getId().equals(c.getTicketId());
    }

    public void mustBeMine(LoginUser me, Ticket t) {
        if (!Ticket.DOING.equals(t.getStatus()) || t.getAgentId() != me.userId()) {
            throw new BizException("先接单才能处理");
        }
    }

    // ---------- 查 ----------

    public Ticket get(long id) {
        Ticket t = mapper.selectById(id);
        if (t == null) {
            throw new BizException(404, "没有这张工单");
        }
        return t;
    }

    /** 风险高的在前，同样风险的先到先接 */
    public List<TicketVO> waiting() {
        return mapper.selectList(Wrappers.<Ticket>lambdaQuery().eq(Ticket::getStatus, Ticket.OPEN)
                .last("ORDER BY FIELD(risk, 'high', 'mid', 'low'), id LIMIT 100")).stream().map(this::vo).toList();
    }

    public PageData<TicketVO> page(int page, int size, String status, String risk, String q, Long agentId) {
        LambdaQueryWrapper<Ticket> where = Wrappers.<Ticket>lambdaQuery()
                .eq(notBlank(status), Ticket::getStatus, status).eq(notBlank(risk), Ticket::getRisk, risk)
                .eq(agentId != null, Ticket::getAgentId, agentId).like(notBlank(q), Ticket::getTitle, q);
        long total = mapper.selectCount(where);
        return new PageData<>(total, mapper.selectList(where.orderByDesc(Ticket::getId).last(Pages.limit(page, size)))
                .stream().map(this::vo).toList());
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    public List<TicketVO> ofCustomer(long customerId) {
        return mapper.selectList(Wrappers.<Ticket>lambdaQuery().eq(Ticket::getCustomerId, customerId)
                .orderByDesc(Ticket::getId).last("LIMIT 50")).stream().map(this::forCustomer).toList();
    }

    public Map<String, Object> detailForCustomer(long customerId, long id) {
        Ticket t = get(id);
        if (t.getCustomerId() != customerId) {
            throw new BizException(404, "没有这张工单");
        }
        return Map.of("ticket", forCustomer(t), "logs", Pages.times(mapper.logs(id)));
    }

    public List<Map<String, Object>> logs(long id) {
        return Pages.times(mapper.logs(id));
    }

    // ---------- 拼成前端要的样子 ----------

    public TicketVO vo(Ticket t) {
        boolean overdue = !Ticket.DONE.equals(t.getStatus()) && t.getDueAt().isBefore(Times.now());
        return new TicketVO(t.getId(), t.getConvId(), t.getCustomerId(), userCache.name(t.getCustomerId()), t.getAgentId(),
                t.getAgentId() == null ? null : userCache.name(t.getAgentId()), t.getTitle(), t.getCategory(), t.getRisk(),
                t.getReason(), t.getStatus(), t.getResolution(), Times.millis(t.getDueAt()), overdue, Times.millis(t.getCreatedAt()),
                Times.millis(t.getTakenAt()), Times.millis(t.getDoneAt()), t.getHandoff() == null ? null : Json.tree(t.getHandoff()),
                refundVO(refundOf(t.getId())));
    }

    /** 前情里有客服内部看的提示，不给顾客 */
    private TicketVO forCustomer(Ticket t) {
        t.setHandoff(null);
        return vo(t);
    }

    Refund refundOf(long ticketId) {
        return refundMapper.selectOne(Wrappers.<Refund>lambdaQuery().eq(Refund::getTicketId, ticketId).last("LIMIT 1"));
    }

    private TicketVO.RefundVO refundVO(Refund r) {
        if (r == null) {
            return null;
        }
        OrderVO o = orderService.vo(orderMapper.selectById(r.getOrderId()));
        return new TicketVO.RefundVO(r.getId(), o.orderNo(), o.productName(), r.getAmount(), r.getReason(), r.getStatus(), r.getHandleNote());
    }

    /** 工单有变化：店里的人都要知道（列表要变），顾客也要知道进度 */
    public TicketVO push(long id, String action) {
        Ticket t = get(id);
        TicketVO vo = vo(t);
        sockets.toStaff(frame(vo, action));
        sockets.toUser(t.getCustomerId(), frame(forCustomer(t), action));
        return vo;
    }

    private ObjectNode frame(TicketVO vo, String action) {
        ObjectNode f = Json.object().put("t", "ticket").put("action", action);
        f.set("ticket", Json.tree(Json.write(vo)));
        return f;
    }
}
