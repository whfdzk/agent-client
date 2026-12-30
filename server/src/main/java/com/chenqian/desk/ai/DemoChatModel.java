package com.chenqian.desk.ai;

import com.chenqian.desk.kb.Words;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * 没配密钥时用的假模型。它看到的提示词和真模型一模一样，只是不会思考：
 * 从资料里挑出和问题用词最像的一两句，原样念出来，标上编号。
 * 所以搜得准它就答得准，搜错了它就照着错的念；它永远不会自己说“我不会”，这一点和真模型不同。
 */
public class DemoChatModel implements ChatModel {

    private final TokenCounter counter;

    public DemoChatModel(TokenCounter counter) {
        this.counter = counter;
    }

    @Override
    public Usage stream(String model, List<Msg> messages, Consumer<String> onText, BooleanSupplier stopped) {
        String system = messages.get(0).content();
        String user = messages.get(messages.size() - 1).content();
        String answer;
        if (system.startsWith(Prompts.DRAFT)) {
            answer = draft(user);
        } else if (system.startsWith(Prompts.SUMMARY)) {
            answer = summary(user);
        } else if (system.startsWith(Prompts.SUGGEST)) {
            answer = part(user, "【资料】").isBlank() ? "您好，这个问题资料里没有写，我帮您核实一下，请稍等几分钟。"
                    : "您好，" + quote(user, lastCustomerLine(user)) + "如果还有不清楚的，您直接跟我说，我帮您核实。";
        } else {
            answer = quote(user, part(user, "【问题】"));
        }
        int said = speak(answer, onText, stopped);
        int prompt = messages.stream().mapToInt(m -> counter.count(m.content())).sum();
        return new Usage(prompt, counter.count(answer.substring(0, said)), true);
    }

    /** 三个字三个字地往外吐，样子和真的流式输出一样。返回说到第几个字 */
    private int speak(String answer, Consumer<String> onText, BooleanSupplier stopped) {
        int i = 0;
        while (i < answer.length() && !stopped.getAsBoolean()) {
            int end = Math.min(answer.length(), i + 3);
            onText.accept(answer.substring(i, end));
            i = end;
            pause();
        }
        return i;
    }

    private void pause() {
        try {
            Thread.sleep(12);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------- 从资料里挑句子 ----------

    private record Line(int block, String text, double score) {}

    private String quote(String user, String question) {
        Set<String> want = new HashSet<>(Words.split(question));
        List<Line> lines = new ArrayList<>();
        int block = 0;
        String number = "";
        List<String> numbers = new ArrayList<>(List.of(""));
        Set<String> heading = Set.of();
        for (String raw : part(user, "【资料】").split("\n")) {
            boolean title = raw.startsWith("[") || raw.startsWith("《");
            if (title) {
                block++;
                number = raw.startsWith("[") ? raw.substring(0, raw.indexOf(']') + 1) : "";
                numbers.add(number);
                heading = new HashSet<>(Words.split(raw));
                continue;
            }
            for (String sentence : raw.split("(?<=[。！？；])")) {
                if (sentence.isBlank() || sentence.startsWith("#")) {
                    continue;
                }
                // 排在前面的资料更可能对，标题对得上的也加分
                double score = overlap(want, sentence) + 0.5 * overlapSet(want, heading) + 1.0 / block;
                lines.add(new Line(block, sentence.trim(), score));
            }
        }
        if (lines.isEmpty()) {
            return "这个我没查到。";
        }
        Line best = lines.stream().max(Comparator.comparingDouble(Line::score)).orElseThrow();
        StringBuilder s = new StringBuilder(best.text);
        int at = lines.indexOf(best);
        // 只有一句常常没头没尾，把同一块里的下一句也带上
        if (at + 1 < lines.size() && lines.get(at + 1).block == best.block && s.length() < 120) {
            s.append(lines.get(at + 1).text);
        }
        return s + numbers.get(best.block);
    }

    private double overlap(Set<String> want, String sentence) {
        return overlapSet(want, new HashSet<>(Words.split(sentence)));
    }

    private double overlapSet(Set<String> want, Set<String> have) {
        return want.stream().filter(have::contains).count();
    }

    // ---------- 整理知识、写前情 ----------

    private String draft(String user) {
        String question = part(user, "【问题】").strip();
        String title = question.length() > 30 ? question.substring(0, 30) : question;
        return title + "\n## " + title + "\n" + part(user, "【怎么解决的】").strip();
    }

    private String summary(String user) {
        List<String> asked = part(user, "【对话】").lines().filter(l -> l.startsWith("顾客：")).map(l -> l.substring(3)).toList();
        if (asked.isEmpty()) {
            return "顾客直接要求转人工，前面没有聊别的。";
        }
        String last = asked.get(asked.size() - 1);
        return "顾客一共问了 " + asked.size() + " 句，先问的是“" + cut(asked.get(0)) + "”"
                + (asked.size() > 1 ? "，最后卡在“" + cut(last) + "”。" : "。");
    }

    private String lastCustomerLine(String user) {
        List<String> asked = part(user, "【对话】").lines().filter(l -> l.startsWith("顾客：")).map(l -> l.substring(3)).toList();
        return asked.isEmpty() ? "" : asked.get(asked.size() - 1);
    }

    private String cut(String s) {
        return s.length() > 40 ? s.substring(0, 40) + "…" : s;
    }

    /** 取出【某某】后面、下一个【】之前的内容 */
    private String part(String text, String mark) {
        int from = text.indexOf(mark);
        if (from < 0) {
            return "";
        }
        int to = text.indexOf("\n【", from + mark.length());
        return text.substring(from + mark.length(), to < 0 ? text.length() : to).strip();
    }
}
