package com.chenqian.desk.kb;

import java.util.List;

/**
 * 搜出来的结果。
 * enough 是“资料够不够回答”的把握，0 到 1；whole 表示这是第一版整篇塞的，没有排名，也谈不上把握；indexVersion 是搜的哪一份知识库。
 */
public record SearchResult(int version, List<Hit> hits, double enough, boolean whole, long tookMs, long indexVersion) {

    /** keywordRank、vectorRank：在两路里各排第几，没进前面就是 null */
    public record Hit(long docId, String title, String section, String text, double score,
                      Integer keywordRank, Integer vectorRank) {}
}
