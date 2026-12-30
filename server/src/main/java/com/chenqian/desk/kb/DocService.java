package com.chenqian.desk.kb;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.PageData;
import com.chenqian.desk.common.Pages;
import com.chenqian.desk.common.Times;
import com.chenqian.desk.shop.Product;
import com.chenqian.desk.shop.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** 知识库文章的增改、审核、作废。只要状态或内容变了，就重新切块、重建索引 */
@Service
@RequiredArgsConstructor
public class DocService {

    public static final Set<String> CATEGORIES = Set.of("商品使用", "故障排查", "售后政策", "物流发货", "活动优惠", "其他");
    private static final int MAX_CONTENT = 8000;

    private final DocMapper mapper;
    private final ChunkMapper chunkMapper;
    private final ProductMapper productMapper;
    private final KbIndex index;
    private final Retriever retriever;
    private final TransactionTemplate tx;

    public record Edit(String title, String category, Long productId, String content, List<Long> replaces) {}

    public record Similar(long id, String title, double score, String content) {}

    public Doc get(long id) {
        Doc d = mapper.selectById(id);
        if (d == null) {
            throw new BizException(404, "没有这篇文章");
        }
        return d;
    }

    public Doc create(Edit req, String status, String source, Long ticketId) {
        check(req);
        Doc d = new Doc();
        d.setTitle(req.title().strip());
        d.setCategory(req.category());
        d.setProductId(req.productId());
        d.setContent(req.content().strip());
        d.setStatus(status);
        d.setSource(source);
        d.setTicketId(ticketId);
        return inOneGo(() -> {
            mapper.insert(d);
            return reindex(d.getId());
        });
    }

    public Doc update(long id, Edit req) {
        check(req);
        get(id);
        return inOneGo(() -> write(id, req));
    }

    /**
     * 审核通过。新的进来，被它替掉的旧文章同时作废。
     * 不作废的话，库里就有两种说法，顾客这次问到新的、下次问到旧的，比没有答案还糟。
     * 所以这几步要么全成，要么全不成，中间断了就当没审过。
     */
    public Doc publish(long id, Edit req, long reviewerId) {
        check(req);
        if (!Doc.DRAFT.equals(get(id).getStatus())) {
            throw new BizException("只有等审核的才能通过");
        }
        return inOneGo(() -> {
            setStatus(id, Doc.PUBLISHED, reviewerId, null);
            Doc saved = write(id, req);
            for (Long old : req.replaces() == null ? List.<Long>of() : req.replaces()) {
                if (old != id) {
                    retire(old, id, reviewerId);
                }
            }
            return saved;
        });
    }

    public void reject(long id, long reviewerId) {
        if (!Doc.DRAFT.equals(get(id).getStatus())) {
            throw new BizException("只有等审核的才能退回");
        }
        setStatus(id, Doc.REJECTED, reviewerId, null);
    }

    public void obsolete(long id, Long replacedBy, long reviewerId) {
        inOneGo(() -> retire(id, replacedBy, reviewerId));
    }

    public void restore(long id, long reviewerId) {
        if (Doc.PUBLISHED.equals(get(id).getStatus())) {
            throw new BizException("本来就在用");
        }
        inOneGo(() -> {
            setStatus(id, Doc.PUBLISHED, reviewerId, null);
            return reindex(id);
        });
    }

    // ---------- 改库的几步 ----------

    /** 库里的几步放进一个事务。提交以后才换内存里那份，搜的人看不到改了一半的样子 */
    private <T> T inOneGo(Supplier<T> steps) {
        T result = tx.execute(s -> steps.get());
        index.reload();
        return result;
    }

    private Doc write(long id, Edit req) {
        mapper.update(null, Wrappers.<Doc>lambdaUpdate().eq(Doc::getId, id).set(Doc::getTitle, req.title().strip())
                .set(Doc::getCategory, req.category()).set(Doc::getProductId, req.productId())
                .set(Doc::getContent, req.content().strip()).set(Doc::getUpdatedAt, Times.now()));
        return reindex(id);
    }

    private Doc retire(long id, Long replacedBy, long reviewerId) {
        if (!Doc.PUBLISHED.equals(get(id).getStatus())) {
            throw new BizException("只有在用的才能作废");
        }
        setStatus(id, Doc.OBSOLETE, reviewerId, replacedBy);
        return reindex(id);
    }

    private Doc reindex(long id) {
        Doc saved = get(id);
        index.save(saved);
        return saved;
    }

    private void setStatus(long id, String status, long reviewerId, Long replacedBy) {
        mapper.update(null, Wrappers.<Doc>lambdaUpdate().eq(Doc::getId, id).set(Doc::getStatus, status)
                .set(Doc::getReviewerId, reviewerId).set(Doc::getReplacedBy, replacedBy).set(Doc::getUpdatedAt, Times.now()));
    }

    private void check(Edit req) {
        if (req.title() == null || req.title().isBlank() || req.title().strip().length() > 60) {
            throw new BizException("标题要 1 到 60 个字");
        }
        if (!CATEGORIES.contains(req.category())) {
            throw new BizException("没有这个分类");
        }
        if (req.content() == null || req.content().isBlank() || req.content().length() > MAX_CONTENT) {
            throw new BizException("正文要 1 到 " + MAX_CONTENT + " 个字");
        }
    }

    // ---------- 查 ----------

    /** 库里已经有的、讲同一件事的，审核时对着看 */
    public List<Similar> similar(Doc d) {
        return retriever.similar(d.getTitle() + "\n" + d.getContent(), d.getId(), 5).stream()
                .map(h -> new Similar(h.docId(), h.title(), h.score(), get(h.docId()).getContent())).toList();
    }

    public PageData<DocVO> page(int page, int size, String q, String status, String category, String source) {
        LambdaQueryWrapper<Doc> where = Wrappers.<Doc>lambdaQuery().eq(has(status), Doc::getStatus, status)
                .eq(has(category), Doc::getCategory, category).eq(has(source), Doc::getSource, source)
                .and(has(q), w -> w.like(Doc::getTitle, q).or().like(Doc::getContent, q));
        long total = mapper.selectCount(where);
        return new PageData<>(total, mapper.selectList(where.orderByDesc(Doc::getUpdatedAt).orderByDesc(Doc::getId)
                .last(Pages.limit(page, size))).stream().map(this::vo).toList());
    }

    private boolean has(String s) {
        return s != null && !s.isBlank();
    }

    public Map<String, Long> counts() {
        Map<String, Long> result = new HashMap<>(Map.of(Doc.DRAFT, 0L, Doc.PUBLISHED, 0L, Doc.OBSOLETE, 0L));
        mapper.countByStatus().forEach(r -> result.put(String.valueOf(r.get("status")), ((Number) r.get("cnt")).longValue()));
        return result;
    }

    public DocVO vo(Doc d) {
        Product p = d.getProductId() == null ? null : productMapper.selectOne(Wrappers.<Product>lambdaQuery().eq(Product::getId, d.getProductId()));
        long chunks = chunkMapper.selectCount(Wrappers.<Chunk>lambdaQuery().eq(Chunk::getDocId, d.getId()));
        return new DocVO(d.getId(), d.getTitle(), d.getCategory(), d.getProductId(), p == null ? null : p.getName(), d.getContent(),
                d.getStatus(), d.getSource(), d.getTicketId(), d.getReplacedBy(), d.getHits() == null ? 0 : d.getHits(), chunks,
                Times.millis(d.getCreatedAt()), Times.millis(d.getUpdatedAt()));
    }
}
