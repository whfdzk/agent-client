package com.chenqian.desk.ai;

import org.springframework.stereotype.Component;

/**
 * 估一段话有多少 token。模型按 token 收钱，一个 token 大约是一个半汉字，或者四个英文字母。
 * 各家切法不一样，这里只求差不多：真模型会在结果里告诉准数，那时以它的为准。
 */
@Component
public class TokenCounter {

    public int count(String text) {
        double n = 0;
        for (char c : text.toCharArray()) {
            n += c < 128 ? 0.25 : 0.7;
        }
        return (int) Math.ceil(n);
    }
}
