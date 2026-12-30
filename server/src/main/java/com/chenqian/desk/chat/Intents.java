package com.chenqian.desk.chat;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 看顾客是来问问题的，还是要查订单、办退款。
 * 用写死的说法判断，不交给模型决定：查谁的订单、能不能退，牵涉到钱和隐私，要走程序写好的路。
 */
final class Intents {

    private static final Set<String> HELLO = Set.of("你好", "您好", "在吗", "在不在", "有人吗", "hi", "hello", "嗨", "你好呀", "在么");
    private static final Set<String> THANKS = Set.of("谢谢", "谢了", "好的", "好的谢谢", "嗯", "嗯嗯", "知道了", "明白了", "ok", "好", "多谢", "谢谢你");
    private static final List<String> ORDER = List.of("到哪", "查订单", "查一下订单", "我的订单", "查物流", "查快递", "物流信息",
            "发货了吗", "发货没", "发了没", "还没发货", "还没到", "没收到货", "快递单号", "单号多少");
    /** 要“办”退款：我要退、帮我退 */
    private static final Pattern DO_REFUND = Pattern.compile("(我要|我想|想要|帮我|给我|申请|麻烦|想).{0,8}(退款|退货|退掉|退了|退钱)");
    /** 只是“问”退款：能不能退、怎么退、退了多久到账 */
    private static final Pattern ASK = Pattern.compile("吗|怎么|如何|能不能|可不可以|多久|几天|什么时候|多少|运费|流程|条件|谁出|？|\\?");

    private Intents() {}

    static String smallTalk(String text) {
        String t = text.toLowerCase().replaceAll("[\\p{Punct}\\s，。！？~～、]", "");
        if (HELLO.contains(t)) {
            return "你好，我是小满。商品怎么用、坏了怎么办、快递到哪了、想退换货，都可以直接问我。";
        }
        return THANKS.contains(t) ? "不客气，有事随时叫我。" : null;
    }

    static boolean order(String text) {
        return ORDER.stream().anyMatch(text::contains);
    }

    static boolean refund(String text) {
        return DO_REFUND.matcher(text).find() && !ASK.matcher(text).find();
    }
}
