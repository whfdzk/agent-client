package com.chenqian.desk.kb;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 把一句话拆成能拿来搜的小块。
 * 中文没有空格，最简单又够用的办法是两个字两个字地拆：“怎么清洗”拆成 怎么、么清、清洗。
 * 英文和数字整个留着，故障代码 E1、型号 K1 才搜得准。
 */
public final class Words {

    /** 每句话都有、搜了也没用的字 */
    private static final Set<String> USELESS = Set.of("怎么", "什么", "么办", "么样", "请问", "可以", "一下", "这个", "那个",
            "你们", "我们", "是不", "不是", "有没", "没有", "能不", "不能", "为什", "么回", "回事", "多少", "如何", "的话", "是什",
            "一个", "就是", "还是", "知道", "想问", "问下", "你好", "您好", "谢谢", "我的", "我想", "想要", "需要", "吗我", "了吗");

    /** 单个字里这些到处都是，拿来比没有意义 */
    private static final String USELESS_CHARS = "的了吗呢啊呀吧哦嘛么我你他它们这那个就是不有没在会能要想和跟也都还很太真给把被让到去来上下里面前后说问下一两几多少怎什为哪谁啥咋行好可以得着过才又再只最更点些儿";

    private Words() {}

    public static List<String> split(String text) {
        List<String> words = new ArrayList<>();
        StringBuilder ascii = new StringBuilder();
        char previous = 0;
        for (char raw : (text + " ").toCharArray()) {
            char c = Character.toLowerCase(raw);
            if (c < 128 && Character.isLetterOrDigit(c)) {
                ascii.append(c);
                previous = 0;
                continue;
            }
            if (!ascii.isEmpty()) {
                words.add(ascii.toString());
                ascii.setLength(0);
            }
            if (!isChinese(c)) {
                previous = 0;
                continue;
            }
            if (previous != 0) {
                String pair = "" + previous + c;
                if (!USELESS.contains(pair)) {
                    words.add(pair);
                }
            }
            previous = c;
        }
        return words;
    }

    /** 一个字一个字地拆，去掉没用的。“炸篮”和“炸锅的篮子”两字一拆对不上，单字能对上 */
    public static Set<String> chars(String text) {
        Set<String> chars = new HashSet<>();
        for (char c : text.toCharArray()) {
            if (isChinese(c) && USELESS_CHARS.indexOf(c) < 0) {
                chars.add(String.valueOf(c));
            }
        }
        return chars;
    }

    static boolean isChinese(char c) {
        return c >= 0x4E00 && c <= 0x9FFF;
    }
}
