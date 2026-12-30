package com.chenqian.desk.kb;

import java.util.HashMap;
import java.util.Map;

/**
 * 不花钱、不联网的向量：把每个字、每两个字各算一个位置，往上加分。
 * 它只看用了哪些字，不懂意思：“水垢”和“壶底一层白的”在它眼里毫无关系。真的向量模型能看出来，这是两者最大的差别。
 */
public class LocalEmbedder implements Embedder {

    private static final int SIZE = 1024;

    @Override
    public String name() {
        return "local-1";
    }

    @Override
    public float[] embed(String text) {
        Map<String, Integer> counts = new HashMap<>();
        for (String w : Words.split(text)) {
            counts.merge(w, 2, Integer::sum); // 两个字的比单个字更能说明意思，多算一倍
        }
        for (char c : text.toCharArray()) {
            if (Words.isChinese(c)) {
                counts.merge(String.valueOf(c), 1, Integer::sum);
            }
        }
        float[] v = new float[SIZE];
        counts.forEach((word, n) -> {
            int h = word.hashCode() * 0x9E3779B1;
            // 正负各一半，两个词不巧撞到同一个位置时，不会总是越加越大
            v[(h >>> 1) % SIZE] += (float) ((h & 1) == 0 ? 1 : -1) * (float) Math.log(1 + n);
        });
        return normalize(v);
    }

    static float[] normalize(float[] v) {
        double sum = 0;
        for (float x : v) {
            sum += x * x;
        }
        float length = (float) Math.sqrt(sum);
        if (length > 0) {
            for (int i = 0; i < v.length; i++) {
                v[i] /= length;
            }
        }
        return v;
    }
}
