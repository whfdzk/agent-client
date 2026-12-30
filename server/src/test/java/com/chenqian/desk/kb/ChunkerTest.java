package com.chenqian.desk.kb;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkerTest {

    @Test
    void 按小节切_小节名跟着走() {
        List<Chunker.Piece> list = Chunker.cut("开头一句。\n## 怎么洗\n先断电。\n再用湿布擦。\n## 不能洗的\n底座不能泡水。");
        assertEquals(List.of("", "怎么洗", "不能洗的"), list.stream().map(Chunker.Piece::section).toList());
        assertEquals("先断电。再用湿布擦。", list.get(1).text());
    }

    @Test
    void 太长的小节按句子切_断开的地方重复一句() {
        String sentence = "这是一句五十个字左右的话，用来把一个小节撑得很长很长，看看它会不会在句子中间断开，还是老老实实断在句号后面。";
        List<Chunker.Piece> list = Chunker.cut("## 长\n" + sentence.repeat(12));
        assertTrue(list.size() > 1);
        for (Chunker.Piece p : list) {
            assertTrue(p.text().length() <= 400 && p.text().endsWith("。"), p.text());
        }
    }
}
