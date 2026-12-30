package com.chenqian.desk.kb;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 顾客怎么说，资料里怎么写。顾客问“坏了保几年”，文章标题是“保修政策”，字面上对不上，就搜不到。
 * 这里把口语对到资料里的说法，搜之前补在问题后面。原来的话一个字不动，补错了也只是多搜一个词。
 * 换成真的向量模型以后，意思相近的词它自己就能对上，这张表的用处会小很多。
 */
final class Synonyms {

    private static final Map<String, String> WORDS = new TreeMap<>();

    static {
        put("保修", "质保", "保几年", "保多久");
        put("运费", "邮费", "快递费");
        put("退货", "退么", "能退", "退掉", "寄回");
        put("换货", "换一个", "换新");
        put("水垢", "水碱", "除垢", "去垢");
        put("故障", "没反应", "坏了", "不转", "不亮", "开不了机");
        put("清洗", "洗干净");
        put("清洁", "擦");
        put("优惠", "便宜", "打折");
        put("优惠券", "满减");
        put("开票", "发票");
        put("少件", "补发");
        put("发货", "多久到", "几天到");
        put("声音", "噪音", "吵");
        put("拆封", "拆开", "撕开", "开封");
        put("破损", "碎了", "裂", "摔坏");
    }

    private Synonyms() {}

    private static void put(String formal, String... spoken) {
        for (String s : spoken) {
            WORDS.put(s, formal);
        }
    }

    static String expand(String question) {
        Set<String> more = new LinkedHashSet<>();
        WORDS.forEach((spoken, formal) -> {
            if (question.contains(spoken) && !question.contains(formal)) {
                more.add(formal);
            }
        });
        return more.isEmpty() ? question : question + " " + String.join(" ", more);
    }
}
