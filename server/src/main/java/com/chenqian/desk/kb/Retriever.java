package com.chenqian.desk.kb;

import com.chenqian.desk.ai.TokenCounter;
import com.chenqian.desk.config.Settings;
import com.chenqian.desk.kb.KbIndex.Entry;
import com.chenqian.desk.kb.KbIndex.Snapshot;
import com.chenqian.desk.kb.SearchResult.Hit;
import com.chenqian.desk.shop.ProductNames;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * 从知识库里找资料。
 *   第一版：整篇整篇塞给模型，塞到装不下为止。每问一句都要为几千字付钱，后面的文章还进不去。
 *   第二版：切成块，按向量搜最像的几块。省了，但“E1”这种代码、相近商品的同一件事，它分不清。
 *   第三版：关键词和向量各搜一遍，合起来重新排，说的是哪个商品就优先哪个商品的，并附上出处。
 */
@Service
@RequiredArgsConstructor
public class Retriever {

    /** 每一路取前这么多去合并 */
    private static final int CANDIDATES = 20;
    /** 合并排名时垫的底。没有它，第一名的分会高得离谱，另一路再怎么说都翻不了盘 */
    private static final int RANK_BASE = 20;
    /** 单个字对上也算一点分，但不能压过整个词 */
    private static final double CHAR_SHARE = 0.3;
    /** “够不够回答”里，两路的最高分到这个数就算满分。40 道调参题加 25 道补充题上试出来的，换向量模型要重试 */
    private static final double FULL_KEYWORD = 15;
    private static final double FULL_VECTOR = 0.4;

    private final KbIndex index;
    private final Embedder embedder;
    private final ProductNames productNames;
    private final TokenCounter tokenCounter;
    private final Settings settings;

    public SearchResult search(int version, String question) {
        long start = System.nanoTime();
        Snapshot s = index.snapshot();
        List<Hit> hits = switch (version) {
            case 1 -> wholeDocs(s);
            case 2 -> byVector(s, question);
            default -> bothWays(s, question);
        };
        double enough = version == 1 ? 0 : enough(s, question);
        return new SearchResult(version, hits, enough, version == 1, (System.nanoTime() - start) / 1_000_000, s.version());
    }

    // ---------- 第一版 ----------

    private List<Hit> wholeDocs(Snapshot s) {
        int room = settings.integer(Settings.CONTEXT_TOKENS);
        List<Hit> hits = new ArrayList<>();
        for (Doc d : s.docs()) {
            room -= tokenCounter.count(d.getTitle() + d.getContent());
            if (room < 0) {
                break; // 装不下了，后面的文章模型根本看不到
            }
            hits.add(new Hit(d.getId(), d.getTitle(), "", d.getContent(), 0, null, null));
        }
        return hits;
    }

    // ---------- 第二版 ----------

    private List<Hit> byVector(Snapshot s, String question) {
        float[] q = embedder.embed(question);
        List<Hit> hits = new ArrayList<>();
        for (Scored x : top(s.entries(), e -> dot(q, e.vector()), settings.integer(Settings.TOP_K))) {
            hits.add(new Hit(x.entry.docId(), x.entry.title(), x.entry.section(), x.entry.text(), round(x.score), null, hits.size() + 1));
        }
        return hits;
    }

    // ---------- 第三版 ----------

    private List<Hit> bothWays(Snapshot s, String question) {
        String wide = Synonyms.expand(question);
        float[] q = embedder.embed(wide);
        ToDoubleFunction<Entry> keyword = keyword(s, wide);
        List<Scored> byWord = top(s.entries(), keyword, CANDIDATES);
        List<Scored> byVector = top(s.entries(), e -> dot(q, e.vector()), CANDIDATES);
        Map<Entry, Integer> wordRank = ranks(byWord);
        Map<Entry, Integer> vectorRank = ranks(byVector);

        Set<Entry> all = new HashSet<>(wordRank.keySet());
        all.addAll(vectorRank.keySet());
        Set<Long> products = productNames.mentioned(question);
        List<Scored> merged = top(List.copyOf(all),
                e -> (rankScore(wordRank.get(e)) + rankScore(vectorRank.get(e))) * productFactor(e, products), CANDIDATES);

        List<Hit> hits = new ArrayList<>();
        Map<Long, Integer> perDoc = new HashMap<>();
        for (Scored x : merged) {
            // 一篇文章最多出两块，免得前几名全是同一篇，别的可能对的看不到
            if (hits.size() < settings.integer(Settings.TOP_K) && perDoc.merge(x.entry.docId(), 1, Integer::sum) <= 2) {
                hits.add(new Hit(x.entry.docId(), x.entry.title(), x.entry.section(), x.entry.text(), round(x.score * 10),
                        wordRank.get(x.entry), vectorRank.get(x.entry)));
            }
        }
        return hits;
    }

    /**
     * 关键词打分（BM25）。一个词在这一块里出现，就按它有多稀罕加分；
     * 出现多次加得越来越少；块越长越要打折，不然长的总占便宜。
     */
    private ToDoubleFunction<Entry> keyword(Snapshot s, String question) {
        Set<String> words = new HashSet<>(Words.split(question));
        Set<String> chars = Words.chars(question);
        return e -> keywordScore(s, words, chars, e);
    }

    private double keywordScore(Snapshot s, Set<String> words, Set<String> chars, Entry e) {
        double score = 0;
        for (String c : chars) {
            score += e.chars().contains(c) ? CHAR_SHARE * s.charWeight(c) : 0;
        }
        for (String w : words) {
            int n = e.words().getOrDefault(w, 0);
            if (n > 0) {
                double longer = 0.4 + 0.6 * e.length() / s.averageLength();
                score += s.weight(w) * n * 2.2 / (n + 1.2 * longer);
            }
        }
        return score;
    }

    /** 两路的分不是一个量级，不能直接加，所以只看名次：两边都靠前的，就是最可能对的 */
    private double rankScore(Integer rank) {
        return rank == null ? 0 : 1.0 / (RANK_BASE + rank);
    }

    /** 问的是炸锅，就别拿水壶的清洗方法来答。没说是哪个商品、或者文章是通用的，都不动 */
    private double productFactor(Entry e, Set<Long> products) {
        if (products.isEmpty() || e.productId() == null) {
            return 1;
        }
        return products.contains(e.productId()) ? 1.2 : 0.4;
    }

    // ---------- 够不够回答 ----------

    /**
     * 资料够不够回答，0 到 1。看两路里最像的那一块有多像，各占一半。
     * 只看分数，不看排名：没有答案的问题也总会有个第一名，但它的分低。
     *
     * 最早不是这么算的，是数“问题里的词有几成能在资料里找到”。听着很对，一试就露馅：
     * 顾客说话带一堆资料里没有的口语，“请问炸篮怎么清洗呀”这种能答的，三十道里倒有大半转了人工。
     *
     * 用第几版搜索都算同一个数，这样三版转人工才比得公平。
     */
    private double enough(Snapshot s, String question) {
        String wide = Synonyms.expand(question);
        float[] q = embedder.embed(wide);
        ToDoubleFunction<Entry> keyword = keyword(s, wide);
        double bestKeyword = 0;
        double bestVector = 0;
        for (Entry e : s.entries()) {
            bestKeyword = Math.max(bestKeyword, keyword.applyAsDouble(e));
            bestVector = Math.max(bestVector, dot(q, e.vector()));
        }
        return round(Math.min(1, bestKeyword / FULL_KEYWORD) / 2 + Math.min(1, bestVector / FULL_VECTOR) / 2);
    }

    // ---------- 找重复 ----------

    /** 和这段话最像的文章，审核草稿时用来提醒：是不是已经有一篇讲这个的了 */
    public List<Hit> similar(String text, long exceptDocId, int size) {
        float[] q = embedder.embed(text);
        Map<Long, Hit> best = new HashMap<>();
        for (Scored x : top(index.snapshot().entries(), e -> dot(q, e.vector()), 60)) {
            if (x.entry.docId() != exceptDocId) {
                best.putIfAbsent(x.entry.docId(), new Hit(x.entry.docId(), x.entry.title(), x.entry.section(), x.entry.text(),
                        round(x.score), null, null));
            }
        }
        return best.values().stream().sorted(Comparator.comparingDouble(Hit::score).reversed()).limit(size).toList();
    }

    // ---------- 小工具 ----------

    private record Scored(Entry entry, double score) {}

    private List<Scored> top(List<Entry> entries, ToDoubleFunction<Entry> score, int size) {
        return entries.stream().map(e -> new Scored(e, score.applyAsDouble(e))).filter(x -> x.score > 0)
                .sorted(Comparator.comparingDouble(Scored::score).reversed()
                        .thenComparing(x -> x.entry.docId())).limit(size).toList();
    }

    private Map<Entry, Integer> ranks(List<Scored> list) {
        Map<Entry, Integer> result = new HashMap<>();
        list.forEach(x -> result.put(x.entry, result.size() + 1));
        return result;
    }

    private static double dot(float[] a, float[] b) {
        double sum = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }

    private static double round(double x) {
        return Math.round(x * 1000) / 1000.0;
    }
}
