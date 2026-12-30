package com.chenqian.desk.admin;

import com.chenqian.desk.common.Json;
import com.chenqian.desk.common.Pages;
import com.chenqian.desk.cost.CostService;
import com.chenqian.desk.cost.Tier;
import com.chenqian.desk.kb.DocMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 总览、答得准不准、费用三个页面的数 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final double MICRO = 1_000_000.0;

    private final StatsMapper mapper;
    private final DocMapper docMapper;
    private final CostService costService;

    // ---------- 总览 ----------

    public Map<String, Object> overview() {
        LocalDateTime today = LocalDate.now().atStartOfDay();
        List<Map<String, Object>> days = days(14);
        Map<String, Object> now = days.get(days.size() - 1);
        Map<String, Object> answers = mapper.answers(today);
        Map<String, Object> t = new HashMap<>(now);
        t.put("aiAnswers", answers.get("answers"));
        t.put("up", answers.get("up"));
        t.put("down", answers.get("down"));
        t.put("tickets", mapper.tickets(today));
        t.put("avgFirstReplySeconds", Math.round(mapper.averageWaitSeconds(today)));
        return Map.of("today", t, "days", days, "waiting", mapper.waiting(), "overdue", mapper.overdue(),
                "reasons", mapper.reasons(today.minusDays(13)));
    }

    /** 数据库里没有的那天要补零，不然图上会断开 */
    private List<Map<String, Object>> days(int count) {
        LocalDate first = LocalDate.now().minusDays(count - 1L);
        Map<String, Map<String, Object>> convs = byDay(mapper.convsPerDay(first.atStartOfDay()));
        Map<String, Map<String, Object>> usage = byDay(mapper.usagePerDay(first.atStartOfDay()));
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String day = first.plusDays(i).toString();
            Map<String, Object> c = convs.getOrDefault(day, Map.of());
            Map<String, Object> u = usage.getOrDefault(day, Map.of());
            double total = number(c.get("convs"));
            double transferred = number(c.get("transferred"));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("day", day);
            row.put("convs", (long) total);
            row.put("transferred", (long) transferred);
            row.put("autoRate", total == 0 ? 0 : round(1 - transferred / total));
            row.put("tokens", (long) number(u.get("tokens")));
            row.put("cost", number(u.get("cost")) / MICRO);
            row.put("main", (long) number(u.get("main")));
            row.put("cheap", (long) number(u.get("cheap")));
            row.put("cached", (long) number(u.get("cached")));
            list.add(row);
        }
        return list;
    }

    private Map<String, Map<String, Object>> byDay(List<Map<String, Object>> rows) {
        Map<String, Map<String, Object>> result = new HashMap<>();
        rows.forEach(r -> result.put(String.valueOf(r.get("day")), r));
        return result;
    }

    // ---------- 答得准不准 ----------

    public Map<String, Object> quality(int days) {
        LocalDateTime since = LocalDate.now().minusDays(Math.max(1, Math.min(90, days)) - 1L).atStartOfDay();
        Map<String, Object> result = new HashMap<>(mapper.answers(since));
        result.put("transferred", mapper.convsPerDay(since).stream().mapToLong(r -> (long) number(r.get("transferred"))).sum());
        result.put("reasons", mapper.reasons(since));
        result.put("bad", Pages.times(mapper.badAnswers(since)).stream().map(this::badAnswer).toList());
        result.put("hotDocs", docMapper.hottest());
        result.put("missed", mapper.missed(since));
        return result;
    }

    private Map<String, Object> badAnswer(Map<String, Object> row) {
        Map<String, Object> r = new HashMap<>(row);
        var answer = Json.tree(String.valueOf(row.get("answer")));
        r.put("question", row.get("question") == null ? "" : Json.tree(String.valueOf(row.get("question"))).path("text").asString(""));
        r.put("answer", answer.path("text").asString(""));
        r.put("citations", answer.path("citations").isArray() ? answer.path("citations") : Json.array());
        return r;
    }

    // ---------- 费用 ----------

    public Map<String, Object> cost(int days) {
        int count = Math.max(1, Math.min(90, days));
        LocalDateTime since = LocalDate.now().minusDays(count - 1L).atStartOfDay();
        Map<String, Object> u = mapper.usageTotal(since);
        double calls = Math.max(1, number(u.get("calls")));
        long saved = (long) number(u.get("saved"));
        Map<String, Object> total = new HashMap<>();
        total.put("calls", (long) number(u.get("calls")));
        total.put("tokens", (long) number(u.get("tokens")));
        total.put("cost", number(u.get("cost")) / MICRO);
        total.put("savedTokens", saved);
        // 省下的大头是提示词，按主力模型的输入价算，往少了估
        total.put("savedCost", costService.cost(Tier.MAIN, saved, 0) / MICRO);
        total.put("cacheRate", round(number(u.get("cached")) / calls));
        total.put("cheapRate", round(number(u.get("cheap")) / calls));
        return Map.of("total", total, "days", days(count), "purposes", inYuan(mapper.usageByPurpose(since)),
                "users", users(since), "prices", List.of(price(Tier.MAIN), price(Tier.CHEAP)));
    }

    private List<Map<String, Object>> users(LocalDateTime since) {
        List<Map<String, Object>> list = inYuan(mapper.usageByUser(since));
        list.forEach(r -> r.put("level", switch (costService.tierOf(((Number) r.get("userId")).longValue())) {
            case MAIN -> "normal";
            case CHEAP -> "cheap";
            case NONE -> "blocked";
        }));
        return list;
    }

    private List<Map<String, Object>> inYuan(List<Map<String, Object>> rows) {
        rows.forEach(r -> r.put("cost", number(r.get("cost")) / MICRO));
        return rows;
    }

    private Map<String, Object> price(Tier tier) {
        return Map.of("tier", tier.code, "model", costService.modelName(tier),
                "input", costService.price(tier.code, "in"), "output", costService.price(tier.code, "out"));
    }

    private static double number(Object o) {
        return o == null ? 0 : ((Number) o).doubleValue();
    }

    private static double round(double x) {
        return Math.round(x * 1000) / 1000.0;
    }
}
