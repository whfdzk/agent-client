package com.chenqian.desk.kb;

import java.util.ArrayList;
import java.util.List;

/**
 * 把文章切成小块。先按小节切，小节太长再按句子切。
 * 切得太大，一块里混着好几件事，搜出来不准，塞给模型也费钱；切得太小，一句话离开上下文就看不懂了。
 */
public final class Chunker {

    private static final int MAX = 320;

    public record Piece(String section, String text) {}

    private Chunker() {}

    public static List<Piece> cut(String content) {
        List<Piece> pieces = new ArrayList<>();
        String section = "";
        StringBuilder body = new StringBuilder();
        for (String line : content.split("\n")) {
            if (line.startsWith("## ")) {
                addSection(pieces, section, body);
                section = line.substring(3).trim();
            } else if (!line.isBlank()) {
                body.append(line.trim()).append('\n');
            }
        }
        addSection(pieces, section, body);
        return pieces;
    }

    private static void addSection(List<Piece> pieces, String section, StringBuilder body) {
        StringBuilder current = new StringBuilder();
        String last = "";
        for (String sentence : sentences(body.toString())) {
            if (!current.isEmpty() && current.length() + sentence.length() > MAX) {
                pieces.add(new Piece(section, current.toString().trim()));
                current.setLength(0);
                current.append(last); // 上一块的最后一句再放一遍，免得一件事正好从中间断开
            }
            current.append(sentence);
            last = sentence;
        }
        if (!current.toString().isBlank()) {
            pieces.add(new Piece(section, current.toString().trim()));
        }
        body.setLength(0);
    }

    static List<String> sentences(String text) {
        List<String> list = new ArrayList<>();
        StringBuilder s = new StringBuilder();
        for (char c : text.toCharArray()) {
            s.append(c);
            if (c == '。' || c == '！' || c == '？' || c == '；' || c == '\n') {
                if (!s.toString().isBlank()) {
                    list.add(s.toString());
                }
                s.setLength(0);
            }
        }
        if (!s.toString().isBlank()) {
            list.add(s.toString());
        }
        return list;
    }
}
