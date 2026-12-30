package com.chenqian.desk.chat;

import com.chenqian.desk.common.Json;
import com.chenqian.desk.shop.OrderService;
import com.chenqian.desk.shop.OrderVO;
import com.chenqian.desk.shop.ProductNames;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Set;

/**
 * AI 能用的工具：查订单、填退款申请。
 * 查可以直接查；退款只能帮忙填好，提交要顾客自己点，同意要客服点。AI 说错话还能改，钱退错了就追不回来了。
 */
@Service
@RequiredArgsConstructor
class ToolService {

    private final OrderService orderService;
    private final ProductNames productNames;
    private final ChatService chatService;

    /** 处理了返回 true，不归这里管返回 false */
    boolean handle(Conversation conv, MessageVO question) {
        String text = question.text();
        boolean refund = Intents.refund(text);
        if (!refund && !Intents.order(text)) {
            return false;
        }
        List<OrderVO> orders = orderService.ofUser(conv.getCustomerId());
        if (orders.isEmpty()) {
            reply(conv, question, "没查到你的订单。是不是用别的账号买的？", List.of());
            return true;
        }
        if (refund) {
            refund(conv, question, orders);
        } else {
            showOrders(conv, question, narrow(orders, text));
        }
        return true;
    }

    private void showOrders(Conversation conv, MessageVO question, List<OrderVO> orders) {
        OrderVO first = orders.get(0);
        String text = orders.size() == 1
                ? first.productName() + " " + first.statusText() + (first.expressStep().isEmpty() ? "。" : "，最新进展：" + first.expressStep())
                : "查到你最近的 " + Math.min(3, orders.size()) + " 个订单：";
        reply(conv, question, text, orders.stream().limit(3).toList());
    }

    private void refund(Conversation conv, MessageVO question, List<OrderVO> orders) {
        List<OrderVO> can = narrow(orders.stream().filter(OrderVO::refundable).toList(), question.text());
        if (can.isEmpty()) {
            reply(conv, question, "没有能申请退款的订单，已经退过或者正在退的不能重复申请。", List.of());
            return;
        }
        if (can.size() > 1) {
            reply(conv, question, "你想退哪一个？点订单下面的“我想退款”。", can.stream().limit(5).toList());
            return;
        }
        String reason = question.text().length() > 100 ? question.text().substring(0, 100) : question.text();
        ObjectNode content = Json.object().put("text", "申请单我帮你填好了。看看理由对不对，点提交以后客服会来处理。").put("reason", reason);
        content.set("order", Json.tree(Json.write(can.get(0))));
        content.putNull("refundId");
        content.put("status", "draft");
        chatService.append(conv.getId(), "ai", null, "refund", content, question.id());
    }

    /** 提到了单号或者商品，就只留那一个 */
    private List<OrderVO> narrow(List<OrderVO> orders, String text) {
        List<OrderVO> byNo = orders.stream().filter(o -> text.contains(o.orderNo())).toList();
        if (!byNo.isEmpty()) {
            return byNo;
        }
        Set<Long> products = productNames.mentioned(text);
        List<OrderVO> byProduct = orders.stream()
                .filter(o -> productNames.mentioned(o.productName()).stream().anyMatch(products::contains)).toList();
        return byProduct.isEmpty() ? orders : byProduct;
    }

    private void reply(Conversation conv, MessageVO question, String text, List<OrderVO> orders) {
        ObjectNode content = Json.object().put("text", text);
        ArrayNode list = content.putArray("orders");
        orders.forEach(o -> list.add(Json.tree(Json.write(o))));
        chatService.append(conv.getId(), "ai", null, orders.isEmpty() ? "text" : "orders", content, question.id());
    }
}
