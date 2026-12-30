package com.chenqian.desk.chat;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.common.Times;
import com.chenqian.desk.config.AppProps;
import com.chenqian.desk.gateway.UserSockets;
import com.chenqian.desk.ticket.Ticket;
import com.chenqian.desk.ticket.TicketMapper;
import com.chenqian.desk.user.UserCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.node.ObjectNode;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** 对话的读和写。谁说了一句话，都从 append 走：存库、更新列表、推给两边 */
@Service
@RequiredArgsConstructor
public class ChatService {

    private static final int PAGE = 50;

    private final ConversationMapper convMapper;
    private final MessageMapper messageMapper;
    private final TicketMapper ticketMapper;
    private final UserCache userCache;
    private final UserSockets sockets;
    private final AppProps props;

    // ---------- 咨询 ----------

    public Conversation current(long customerId) {
        Conversation c = convMapper.selectOne(Wrappers.<Conversation>lambdaQuery().eq(Conversation::getCustomerId, customerId)
                .ne(Conversation::getStatus, Conversation.CLOSED).orderByDesc(Conversation::getId).last("LIMIT 1"));
        return c == null ? create(customerId) : c;
    }

    public Conversation startNew(long customerId) {
        Conversation now = current(customerId);
        if (!Conversation.AI.equals(now.getStatus())) {
            throw new BizException("还有客服在处理你的问题，等他处理完再开始新的");
        }
        if (now.getTitle().isEmpty()) {
            return now; // 还一句都没说，就用这个，不留一堆空的
        }
        convMapper.close(now.getId());
        return create(customerId);
    }

    private Conversation create(long customerId) {
        Conversation c = new Conversation();
        c.setCustomerId(customerId);
        c.setStatus(Conversation.AI);
        convMapper.insert(c);
        return convMapper.selectById(c.getId());
    }

    public Conversation mustBeMine(long customerId, long convId) {
        Conversation c = convMapper.selectById(convId);
        if (c == null || c.getCustomerId() != customerId) {
            throw new BizException(404, "没有这次咨询");
        }
        return c;
    }

    public Conversation get(long convId) {
        Conversation c = convMapper.selectById(convId);
        if (c == null) {
            throw new BizException(404, "没有这次咨询");
        }
        return c;
    }

    public List<ConvVO> history(long customerId) {
        return convMapper.selectList(Wrappers.<Conversation>lambdaQuery().eq(Conversation::getCustomerId, customerId)
                .ne(Conversation::getTitle, "").orderByDesc(Conversation::getId).last("LIMIT 50")).stream().map(this::vo).toList();
    }

    public ConvVO vo(Conversation c) {
        Ticket t = c.getTicketId() == null ? null : ticketMapper.selectById(c.getTicketId());
        return new ConvVO(c.getId(), c.getStatus(), c.getTitle(), c.getLastText(), Times.millis(c.getLastAt()),
                Times.millis(c.getCreatedAt()), c.getCustomerId(), userCache.name(c.getCustomerId()), c.getAgentId(),
                c.getAgentId() == null ? null : userCache.name(c.getAgentId()), c.getTicketId(),
                t == null ? null : t.getRisk(), t == null ? null : t.getReason(), c.getRating());
    }

    /** 状态变了，告诉顾客和接手的客服 */
    public void pushConv(long convId) {
        Conversation c = get(convId);
        ObjectNode frame = Json.object().put("t", "conv");
        frame.set("conv", Json.tree(Json.write(vo(c))));
        sockets.toUser(c.getCustomerId(), frame);
        sockets.toUser(c.getAgentId(), frame);
    }

    // ---------- 说话 ----------

    public MessageVO append(long convId, String sender, Long senderId, String type, ObjectNode content, Long questionId) {
        Message m = new Message();
        m.setConvId(convId);
        m.setSender(sender);
        m.setSenderId(senderId);
        m.setType(type);
        m.setContent(content.toString());
        m.setQuestionId(questionId);
        m.setFeedback(0);
        m.setCreatedAt(Times.now());
        messageMapper.insert(m);
        String line = content.path("text").asString("").replace('\n', ' ');
        convMapper.touch(convId, line.length() > 60 ? line.substring(0, 60) : line, "customer".equals(sender));
        MessageVO vo = vo(m);
        push(convId, "msg", vo);
        return vo;
    }

    public void system(long convId, String text) {
        append(convId, "system", null, "text", Json.object().put("text", text), null);
    }

    /** 提醒一句，并且放一个转人工按钮 */
    public void offerHuman(long convId, String text) {
        append(convId, "ai", null, "text", Json.object().put("text", text).put("offerHuman", true), null);
    }

    public void replaceContent(long messageId, ObjectNode content) {
        Message patch = new Message();
        patch.setId(messageId);
        patch.setContent(content.toString());
        messageMapper.updateById(patch);
        Message m = messageMapper.selectById(messageId);
        push(m.getConvId(), "msg-update", vo(m));
    }

    private void push(long convId, String type, MessageVO vo) {
        Conversation c = get(convId);
        ObjectNode frame = Json.object().put("t", type);
        frame.set("m", Json.tree(Json.write(vo)));
        sockets.toUser(c.getCustomerId(), frame);
        sockets.toUser(c.getAgentId(), frame);
    }

    // ---------- 读 ----------

    public List<MessageVO> latest(long convId) {
        return page(convId, null, null);
    }

    public List<MessageVO> page(long convId, Long before, Long after) {
        boolean forward = after != null;
        List<Message> list = messageMapper.selectList(Wrappers.<Message>lambdaQuery().eq(Message::getConvId, convId)
                .lt(before != null, Message::getId, before).gt(forward, Message::getId, after)
                .orderBy(true, forward, Message::getId).last("LIMIT " + PAGE));
        if (!forward) {
            Collections.reverse(list);
        }
        return list.stream().map(this::vo).toList();
    }

    public List<MessageVO> all(long convId) {
        return messageMapper.selectList(Wrappers.<Message>lambdaQuery().eq(Message::getConvId, convId)
                .orderByAsc(Message::getId).last("LIMIT 500")).stream().map(this::vo).toList();
    }

    public MessageVO vo(Message m) {
        String name = switch (m.getSender()) {
            case "ai" -> props.botName();
            case "system" -> "";
            default -> userCache.name(m.getSenderId());
        };
        return new MessageVO(m.getId(), m.getConvId(), m.getSender(), name, m.getType(), Json.tree(m.getContent()),
                m.getFeedback(), Times.millis(m.getCreatedAt()));
    }

    /** 写成“谁：说了什么”，给模型看，也给前情用 */
    public String transcript(List<MessageVO> messages, int last) {
        List<MessageVO> said = messages.stream().filter(m -> !"system".equals(m.sender())).toList();
        return said.subList(Math.max(0, said.size() - last), said.size()).stream().map(m -> {
            String who = switch (m.sender()) {
                case "customer" -> "顾客";
                case "ai" -> props.botName();
                default -> "客服";
            };
            return who + "：" + m.text().replace('\n', ' ');
        }).collect(Collectors.joining("\n"));
    }
}
