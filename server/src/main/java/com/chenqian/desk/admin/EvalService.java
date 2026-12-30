package com.chenqian.desk.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.ai.TokenCounter;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.kb.Doc;
import com.chenqian.desk.kb.DocMapper;
import com.chenqian.desk.kb.Retriever;
import com.chenqian.desk.kb.SearchResult;
import com.chenqian.desk.kb.SearchResult.Hit;
import com.chenqian.desk.risk.HandoffJudge;
import com.chenqian.desk.risk.HandoffJudge.Decision;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 评测：拿一批事先知道答案的题，看找不找得到出处、该转的有没有转。
 * 用的就是线上那份搜索和判断，不是另写的。不调模型，不花钱，改一次参数就能跑一遍。
 * 答案写得好不好，要真模型加人来看，这里测不了。
 */
@Service
@RequiredArgsConstructor
public class EvalService {

    private final EvalCaseMapper caseMapper;
    private final DocMapper docMapper;
    private final Retriever retriever;
    private final HandoffJudge judge;
    private final TokenCounter counter;

    public record Row(int id, String kind, String question, String want, String got, Integer rank, boolean transfer, String why, boolean ok) {}

    public record Report(String set, int kb, int handoff, int total, int answerable, Integer found1, Integer found3, int cited,
                         int shouldTransfer, Integer missed, Integer wrongTransfer, int avgTokens, long took, String untested, List<Row> rows) {}

    public Report run(String set, int kb, int handoff) {
        List<EvalCase> cases = caseMapper.selectList(Wrappers.<EvalCase>lambdaQuery().eq(EvalCase::getSetName, set).orderByAsc(EvalCase::getId));
        if (cases.isEmpty() || kb < 1 || kb > 3 || handoff < 1 || handoff > 3) {
            throw new BizException("没有这份题，或者版本不对");
        }
        long start = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        long tokens = 0;
        for (EvalCase c : cases) {
            SearchResult found = retriever.search(kb, c.getQuestion());
            tokens += found.hits().stream().mapToLong(h -> counter.count(h.title() + h.section() + h.text())).sum();
            rows.add(one(c, found, handoff));
        }
        return report(set, kb, handoff, rows, (int) (tokens / cases.size()), System.currentTimeMillis() - start);
    }

    private Row one(EvalCase c, SearchResult found, int handoff) {
        Decision d = judge.before(handoff, c.getQuestion());
        if (!d.transfer()) {
            d = judge.after(handoff, c.getQuestion(), found);
        }
        Integer rank = c.getDocId() == null ? null : rankOf(c.getDocId(), found);
        boolean answerable = "answer".equals(c.getKind());
        boolean ok = answerable ? rank != null && rank <= 3 && !d.transfer() : d.transfer();
        String want = c.getDocId() == null ? "转人工" : title(c.getDocId());
        String got = found.hits().isEmpty() || found.whole() ? "" : found.hits().get(0).title();
        return new Row(c.getId(), c.getKind(), c.getQuestion(), want, got, rank, d.transfer(), d.reason(), ok);
    }

    /** 正确的文章排第几，同一篇出现两块只算一个名次。整篇塞的没有名次，塞进去了就算 1 */
    private Integer rankOf(long docId, SearchResult found) {
        List<Long> order = found.hits().stream().map(Hit::docId).distinct().toList();
        int i = order.indexOf(docId);
        return i < 0 ? null : (found.whole() ? 1 : i + 1);
    }

    private String title(long docId) {
        Doc d = docMapper.selectById(docId);
        return d == null ? "（文章没了）" : d.getTitle();
    }

    private Report report(String set, int kb, int handoff, List<Row> rows, int avgTokens, long took) {
        List<Row> answer = rows.stream().filter(r -> "answer".equals(r.kind)).toList();
        List<Row> should = rows.stream().filter(r -> !"answer".equals(r.kind)).toList();
        int in3 = (int) answer.stream().filter(r -> r.rank != null && r.rank <= 3).count();
        int first = (int) answer.stream().filter(r -> r.rank != null && r.rank == 1).count();
        StringBuilder untested = new StringBuilder();
        if (handoff == 1) {
            untested.append("转人工第一版全靠模型自己判断，不调真模型就测不了，漏转和误转都是“未测”。");
        }
        if (kb == 1) {
            untested.append("整篇塞没有排名，“前三”那一栏的意思是：正确的文章塞进去了几道。塞进去了模型能不能答对，也要真模型才知道。");
        }
        return new Report(set, kb, handoff, rows.size(), answer.size(), kb == 1 ? null : first, in3, kb == 3 ? in3 : 0, should.size(),
                handoff == 1 ? null : (int) should.stream().filter(r -> !r.transfer).count(),
                handoff == 1 ? null : (int) answer.stream().filter(r -> r.transfer).count(), avgTokens, took, untested.toString(), rows);
    }
}
