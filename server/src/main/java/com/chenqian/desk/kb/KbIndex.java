package com.chenqian.desk.kb;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.shop.ProductNames;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 整个知识库放在内存里的一份，搜索都在这上面做。几百篇文章、几千块，挨个算一遍也就几毫秒。
 * 到了几十万块，再换成专门的向量数据库。
 * 文章一变就整份重建、整份换掉，正在搜的人用的还是旧的那份，不会搜到一半。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KbIndex {

    /** 一块，加上搜索要用的东西 */
    public record Entry(long docId, String title, Long productId, String section, String text,
                        Map<String, Integer> words, Set<String> chars, int length, float[] vector) {}

    /** 整份索引。version 每次重建加一，现成答案的缓存靠它知道知识库变过了 */
    public record Snapshot(long version, List<Entry> entries, List<Doc> docs, Map<String, Integer> docCount,
                           Map<String, Integer> charCount, double averageLength) {

        /** 这个词有多能说明问题：到处都有的不值钱，只在几块里出现的很值钱 */
        public double weight(String word) {
            return rare(docCount.getOrDefault(word, 0));
        }

        public double charWeight(String c) {
            return rare(charCount.getOrDefault(c, 0));
        }

        private double rare(int n) {
            return Math.log(1 + (entries.size() - n + 0.5) / (n + 0.5));
        }
    }

    private final DocMapper docMapper;
    private final ChunkMapper chunkMapper;
    private final Embedder embedder;
    private final ProductNames productNames;
    private volatile Snapshot snapshot;

    public Snapshot snapshot() {
        return snapshot;
    }

    @PostConstruct
    void start() {
        // 第一次启动、换了向量模型，都要把所有文章重新算一遍
        long usable = chunkMapper.selectCount(Wrappers.<Chunk>lambdaQuery().eq(Chunk::getModel, embedder.name()));
        long all = chunkMapper.selectCount(null);
        if (usable == 0 || usable != all) {
            reindexAll();
        } else {
            reload();
        }
    }

    public int reindexAll() {
        List<Doc> docs = published();
        chunkMapper.delete(null);
        docs.forEach(this::saveChunks);
        reload();
        log.info("知识库重新切块：{} 篇，{} 块，向量用 {}", docs.size(), snapshot.entries.size(), embedder.name());
        return snapshot.entries.size();
    }

    /** 一篇文章变了以后重新切块，不在用的，块全删掉。只改库，提交以后再调 reload 换内存里那份 */
    public void save(Doc doc) {
        chunkMapper.delete(Wrappers.<Chunk>lambdaQuery().eq(Chunk::getDocId, doc.getId()));
        if (Doc.PUBLISHED.equals(doc.getStatus())) {
            saveChunks(doc);
        }
    }

    private void saveChunks(Doc doc) {
        int seq = 0;
        for (Chunker.Piece p : Chunker.cut(doc.getContent())) {
            Chunk c = new Chunk();
            c.setDocId(doc.getId());
            c.setSeq(seq++);
            c.setSection(p.section());
            c.setText(p.text());
            c.setModel(embedder.name());
            c.setVector(toBytes(embedder.embed(searchText(doc.getTitle(), p.section(), p.text()))));
            chunkMapper.insert(c);
        }
    }

    /** 标题和小节名也算进去。正文里常常只写“倒掉滤网里的油”，不提是哪个商品 */
    private static String searchText(String title, String section, String text) {
        return title + "\n" + section + "\n" + text;
    }

    public synchronized void reload() {
        Map<Long, Doc> docs = new HashMap<>();
        published().forEach(d -> docs.put(d.getId(), d));
        List<Entry> entries = new ArrayList<>();
        Map<String, Integer> docCount = new HashMap<>();
        Map<String, Integer> charCount = new HashMap<>();
        long total = 0;
        for (Chunk c : chunkMapper.selectList(Wrappers.<Chunk>lambdaQuery().orderByAsc(Chunk::getDocId).orderByAsc(Chunk::getSeq))) {
            Doc d = docs.get(c.getDocId());
            if (d == null) {
                continue;
            }
            String text = searchText(d.getTitle(), c.getSection(), c.getText());
            List<String> words = Words.split(text);
            Set<String> chars = Words.chars(text);
            chars.forEach(x -> charCount.merge(x, 1, Integer::sum));
            Map<String, Integer> counts = new HashMap<>();
            words.forEach(w -> counts.merge(w, 1, Integer::sum));
            counts.keySet().forEach(w -> docCount.merge(w, 1, Integer::sum));
            total += words.size();
            entries.add(new Entry(d.getId(), d.getTitle(), productOf(d), c.getSection(), c.getText(), counts, chars, words.size(),
                    toFloats(c.getVector())));
        }
        long version = snapshot == null ? System.currentTimeMillis() : snapshot.version + 1;
        snapshot = new Snapshot(version, entries, published(), docCount, charCount,
                entries.isEmpty() ? 1 : (double) total / entries.size());
    }

    /** 从工单来的文章常常没填商品，看标题里提到了哪个 */
    private Long productOf(Doc d) {
        if (d.getProductId() != null) {
            return d.getProductId();
        }
        Set<Long> found = new HashSet<>(productNames.mentioned(d.getTitle()));
        return found.size() == 1 ? found.iterator().next() : null;
    }

    private List<Doc> published() {
        return docMapper.selectList(Wrappers.<Doc>lambdaQuery().eq(Doc::getStatus, Doc.PUBLISHED).orderByAsc(Doc::getId));
    }

    private static byte[] toBytes(float[] v) {
        ByteBuffer b = ByteBuffer.allocate(v.length * 4);
        b.asFloatBuffer().put(v);
        return b.array();
    }

    private static float[] toFloats(byte[] bytes) {
        float[] v = new float[bytes.length / 4];
        ByteBuffer.wrap(bytes).asFloatBuffer().get(v);
        return v;
    }
}
