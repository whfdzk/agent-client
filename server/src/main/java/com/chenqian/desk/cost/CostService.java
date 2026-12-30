package com.chenqian.desk.cost;

import com.chenqian.desk.ai.ChatModel;
import com.chenqian.desk.config.AppProps;
import com.chenqian.desk.config.Settings;
import com.chenqian.desk.config.Versions;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;

/**
 * 管住花钱。
 *   第一版：不管。有人写个脚本一直问，一晚上就能把一个月的预算刷完。
 *   第二版：每人每天、每分钟限次数。拦得住刷的人，可一次问一个字和一次贴五百字算一样，认真咨询的老顾客也会被拦。
 *   第三版：按 token 记账。用得多了换便宜的模型，再多就不调模型、直接给资料原文，但不会不理他；同样的问题用现成答案。
 * 每分钟的次数第三版也限，那是防脚本的，和花多少钱是两回事。
 */
@Service
@RequiredArgsConstructor
public class CostService {

    /** blocked 不为空就是不让问了，内容直接告诉顾客 */
    public record Pass(Tier tier, String blocked) {}

    private final Versions versions;
    private final Settings settings;
    private final UsageMapper mapper;
    private final StringRedisTemplate redis;
    private final AppProps props;

    // ---------- 问之前 ----------

    public Pass enter(long userId) {
        int version = versions.cost();
        if (version == 1) {
            return new Pass(Tier.MAIN, null);
        }
        long now = System.currentTimeMillis();
        long inMinute = count("kf:rate:" + userId + ":" + now / 60_000, Duration.ofMinutes(2));
        if (inMinute > settings.integer(Settings.MINUTE_LIMIT)) {
            return new Pass(Tier.NONE, "问得有点快，歇一分钟再问我。");
        }
        if (version == 2) {
            long today = count("kf:count:" + LocalDate.now() + ":" + userId, Duration.ofDays(2));
            return today > settings.integer(Settings.DAILY_COUNT)
                    ? new Pass(Tier.NONE, "今天问我的次数用完了，明天再来，或者点下面转人工。") : new Pass(Tier.MAIN, null);
        }
        return new Pass(tierOf(userId), null);
    }

    /** 第三版：看今天已经用了多少 token */
    public Tier tierOf(long userId) {
        long mine = read(userKey(userId));
        if (mine >= settings.integer(Settings.HARD_TOKENS)) {
            return Tier.NONE;
        }
        long shop = read(shopKey());
        long shopLimit = (long) settings.number(Settings.SHOP_TOKENS);
        // 光按人限不够：有人注册一千个号，每个号都没超，加起来照样把钱花光。
        // 全店到了上限先换便宜的，到了两倍就谁都不调模型，这才是真正的封顶
        if (shop >= shopLimit * 2) {
            return Tier.NONE;
        }
        return shop >= shopLimit || mine >= settings.integer(Settings.SOFT_TOKENS) ? actual(Tier.CHEAP) : Tier.MAIN;
    }

    // ---------- 问之后记账 ----------

    /** 不管哪一版都记，不然没法比 */
    public void record(long userId, Long convId, String purpose, Tier tier, ChatModel.Usage used) {
        Usage u = new Usage();
        u.setUserId(userId);
        u.setConvId(convId);
        u.setPurpose(purpose);
        u.setTier(actual(tier).code);
        u.setModel(modelName(tier));
        u.setPromptTokens(used.prompt());
        u.setCompletionTokens(used.completion());
        u.setSavedTokens(0);
        u.setCost(cost(tier, used.prompt(), used.completion()));
        u.setEstimated(used.estimated() ? 1 : 0);
        mapper.insert(u);
        // 只有回答顾客的才算到他头上，客服点“AI 建议”花的钱不该算顾客的
        long tokens = used.prompt() + used.completion();
        if ("answer".equals(purpose)) {
            add(userKey(userId), tokens);
        }
        add(shopKey(), tokens);
    }

    /** 用了现成答案：一分钱没花，记一笔省了多少 */
    public void recordCached(long userId, Long convId, int savedTokens) {
        Usage u = new Usage();
        u.setUserId(userId);
        u.setConvId(convId);
        u.setPurpose("answer");
        u.setTier("cache");
        u.setModel("现成答案");
        u.setPromptTokens(0);
        u.setCompletionTokens(0);
        u.setSavedTokens(savedTokens);
        u.setCost(0L);
        u.setEstimated(1);
        mapper.insert(u);
    }

    /** 单价写的是“每一百万个 token 多少元”，正好 token 数乘单价就是百万分之一元 */
    public long cost(Tier tier, long prompt, long completion) {
        String t = actual(tier) == Tier.CHEAP ? "cheap" : "main";
        return Math.round(prompt * price(t, "in") + completion * price(t, "out"));
    }

    public double price(String tier, String direction) {
        return settings.number("price." + tier + "." + direction);
    }

    /** 演示模式没有真的模型名，用一眼能看出来的假名字 */
    public String modelName(Tier tier) {
        AppProps.Ai ai = props.ai();
        if (!ai.ready()) {
            return tier == Tier.CHEAP ? "演示-便宜" : "演示-主力";
        }
        return actual(tier) == Tier.CHEAP ? ai.cheapModel() : ai.model();
    }

    /** 没填便宜模型，就没有便宜的可换，调的还是主力，账也按主力的记 */
    private Tier actual(Tier tier) {
        return tier == Tier.CHEAP && props.ai().ready() && props.ai().cheapModel().isBlank() ? Tier.MAIN : tier;
    }

    // ---------- Redis 里的计数 ----------

    private String userKey(long userId) {
        return "kf:tokens:" + LocalDate.now() + ":" + userId;
    }

    private String shopKey() {
        return "kf:tokens:" + LocalDate.now() + ":shop";
    }

    private long count(String key, Duration keep) {
        Long n = redis.opsForValue().increment(key);
        redis.expire(key, keep);
        return n == null ? 0 : n;
    }

    private void add(String key, long n) {
        redis.opsForValue().increment(key, n);
        redis.expire(key, Duration.ofDays(2));
    }

    private long read(String key) {
        String v = redis.opsForValue().get(key);
        return v == null ? 0 : Long.parseLong(v);
    }
}
