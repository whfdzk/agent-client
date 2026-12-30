package com.chenqian.desk.cost;

import com.chenqian.desk.common.Json;
import com.chenqian.desk.kb.KbIndex;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 现成答案。“怎么开发票”一天有几十个人问，答案都一样，没必要每次都花钱让模型再说一遍。
 * 键里带着知识库的版本号：文章一改，版本变了，旧答案自然就用不上了，不用一条条去删。
 */
@Component
@RequiredArgsConstructor
public class AnswerCache {

    private static final Duration KEEP = Duration.ofHours(24);
    /** 带这些字的，要看前面聊了什么、或者只跟他自己有关，不能拿别人的答案给他 */
    private static final List<String> PERSONAL = List.of("它", "这个", "那个", "刚才", "刚刚", "上面", "我的订单", "我买的", "我那", "还是不", "还没", "单号");

    /** citations 是出处列表的 JSON */
    public record Saved(String text, String citations, int tokens) {}

    private final StringRedisTemplate redis;
    private final KbIndex index;

    /** 这句话离开上下文还看得懂，而且谁问都一样 */
    public boolean usable(String question) {
        return question.length() >= 4 && question.length() <= 60 && PERSONAL.stream().noneMatch(question::contains)
                && question.chars().filter(Character::isDigit).count() < 5; // 五位以上的数字多半是电话、单号
    }

    public Saved get(String question, int kbVersion) {
        String json = redis.opsForValue().get(key(index.snapshot().version(), question, kbVersion));
        return json == null ? null : Json.read(json, Saved.class);
    }

    /** indexVersion 是找资料那一刻的知识库编号。正答着文章改了，编号就对不上，这份旧答案谁也取不到 */
    public void put(long indexVersion, String question, int kbVersion, Saved saved) {
        redis.opsForValue().set(key(indexVersion, question, kbVersion), Json.write(saved), KEEP);
    }

    /** 标点、空格、语气词不一样，算同一句。真的换了说法就不算，宁可多花一次钱，也不能答错 */
    static String normalize(String question) {
        StringBuilder s = new StringBuilder();
        for (char c : question.toLowerCase().toCharArray()) {
            if (Character.isLetterOrDigit(c) && "啊呀呢吧哦嘛哈".indexOf(c) < 0) {
                s.append(c);
            }
        }
        return s.toString().replace("请问", "").replace("你好", "").replace("您好", "").replace("一下", "");
    }

    private static String key(long indexVersion, String question, int kbVersion) {
        return "kf:answer:" + indexVersion + ":" + kbVersion + ":" + normalize(question);
    }
}
