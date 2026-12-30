package com.chenqian.desk.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenqian.desk.ai.TokenCounter;
import com.chenqian.desk.auth.LoginUser;
import com.chenqian.desk.auth.TokenService;
import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.PageData;
import com.chenqian.desk.common.Pages;
import com.chenqian.desk.common.R;
import com.chenqian.desk.common.Times;
import com.chenqian.desk.config.Settings;
import com.chenqian.desk.gateway.UserSockets;
import com.chenqian.desk.kb.Doc;
import com.chenqian.desk.kb.DocService;
import com.chenqian.desk.kb.DocVO;
import com.chenqian.desk.kb.KbIndex;
import com.chenqian.desk.kb.Retriever;
import com.chenqian.desk.kb.SearchResult;
import com.chenqian.desk.risk.HandoffJudge;
import com.chenqian.desk.risk.RiskRule;
import com.chenqian.desk.risk.RiskService;
import com.chenqian.desk.shop.ProductMapper;
import com.chenqian.desk.ticket.TicketService;
import com.chenqian.desk.user.User;
import com.chenqian.desk.user.UserMapper;
import com.chenqian.desk.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 管理员用的接口 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final StatsService statsService;
    private final DocService docService;
    private final KbIndex index;
    private final Retriever retriever;
    private final HandoffJudge judge;
    private final TokenCounter counter;
    private final TicketService ticketService;
    private final ProductMapper productMapper;
    private final RiskService riskService;
    private final Settings settings;
    private final EvalService evalService;
    private final VersionService versionService;
    private final UserMapper userMapper;
    private final UserService userService;
    private final TokenService tokenService;
    private final UserSockets sockets;

    public record TryReq(String question, int version) {}

    public record TextReq(String text) {}

    public record SettingReq(String name, String value) {}

    public record EvalReq(String set, int kb, int handoff) {}

    public record CreateUserReq(String username, String password, String nickname) {}

    public record StatusReq(int status) {}

    public record VersionReq(String key, int version) {}

    // ---------- 统计 ----------

    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(statsService.overview());
    }

    @GetMapping("/quality")
    public R<Map<String, Object>> quality(@RequestParam(defaultValue = "7") int days) {
        return R.ok(statsService.quality(days));
    }

    @GetMapping("/cost")
    public R<Map<String, Object>> cost(@RequestParam(defaultValue = "14") int days) {
        return R.ok(statsService.cost(days));
    }

    @PostMapping("/eval/run")
    public R<EvalService.Report> eval(@RequestBody EvalReq req) {
        return R.ok(evalService.run(req.set(), req.kb(), req.handoff()));
    }

    // ---------- 知识库 ----------

    @GetMapping("/docs")
    public R<Map<String, Object>> docs(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(required = false) String q, @RequestParam(required = false) String status,
                                       @RequestParam(required = false) String category, @RequestParam(required = false) String source) {
        PageData<DocVO> p = docService.page(page, size, q, status, category, source);
        return R.ok(Map.of("total", p.total(), "list", p.list(), "counts", docService.counts()));
    }

    @GetMapping("/docs/{id}")
    public R<Map<String, Object>> doc(@PathVariable long id) {
        Doc d = docService.get(id);
        Map<String, Object> map = new HashMap<>();
        map.put("doc", docService.vo(d));
        map.put("similar", docService.similar(d));
        map.put("ticket", d.getTicketId() == null ? null : ticketService.vo(ticketService.get(d.getTicketId())));
        return R.ok(map);
    }

    @PostMapping("/docs")
    public R<DocVO> createDoc(@RequestBody DocService.Edit req) {
        return R.ok(docService.vo(docService.create(req, Doc.PUBLISHED, "manual", null)));
    }

    @PutMapping("/docs/{id}")
    public R<DocVO> updateDoc(@PathVariable long id, @RequestBody DocService.Edit req) {
        return R.ok(docService.vo(docService.update(id, req)));
    }

    @PostMapping("/docs/{id}/publish")
    public R<DocVO> publish(LoginUser me, @PathVariable long id, @RequestBody DocService.Edit req) {
        return R.ok(docService.vo(docService.publish(id, req, me.userId())));
    }

    @PostMapping("/docs/{id}/reject")
    public R<Void> reject(LoginUser me, @PathVariable long id) {
        docService.reject(id, me.userId());
        return R.ok();
    }

    @PostMapping("/docs/{id}/obsolete")
    public R<Void> obsolete(LoginUser me, @PathVariable long id) {
        docService.obsolete(id, null, me.userId());
        return R.ok();
    }

    @PostMapping("/docs/{id}/restore")
    public R<Void> restore(LoginUser me, @PathVariable long id) {
        docService.restore(id, me.userId());
        return R.ok();
    }

    @GetMapping("/products")
    public R<List<Map<String, Object>>> products() {
        return R.ok(productMapper.selectList(null).stream()
                .map(p -> Map.<String, Object>of("id", p.getId(), "name", p.getName(), "model", p.getModel())).toList());
    }

    @PostMapping("/kb/try")
    public R<Map<String, Object>> tryKb(@RequestBody TryReq req) {
        if (req.question() == null || req.question().isBlank() || req.version() < 1 || req.version() > 3) {
            throw new BizException("写一句话试试");
        }
        SearchResult r = retriever.search(req.version(), req.question());
        int tokens = r.hits().stream().mapToInt(h -> counter.count(h.title() + h.section() + h.text())).sum();
        boolean enough = !judge.after(2, req.question(), r).transfer();
        return R.ok(Map.of("took", r.tookMs(), "tokens", tokens, "enough", enough, "sure", r.enough(), "hits", r.hits()));
    }

    @PostMapping("/kb/reindex")
    public R<Map<String, Object>> reindex() {
        long start = System.currentTimeMillis();
        int chunks = index.reindexAll();
        return R.ok(Map.of("docs", index.snapshot().docs().size(), "chunks", chunks, "took", System.currentTimeMillis() - start));
    }

    // ---------- 转人工规则、设置 ----------

    @GetMapping("/rules")
    public R<List<RiskRule>> rules() {
        return R.ok(riskService.all());
    }

    @PostMapping("/rules")
    public R<RiskRule> addRule(@RequestBody RiskRule req) {
        return R.ok(riskService.save(null, req));
    }

    @PutMapping("/rules/{id}")
    public R<RiskRule> updateRule(@PathVariable long id, @RequestBody RiskRule req) {
        return R.ok(riskService.save(id, req));
    }

    @DeleteMapping("/rules/{id}")
    public R<Void> deleteRule(@PathVariable long id) {
        riskService.delete(id);
        return R.ok();
    }

    @PostMapping("/rules/test")
    public R<Map<String, String>> testRule(@RequestBody TextReq req) {
        RiskService.Hit hit = riskService.check(req.text() == null ? "" : req.text());
        return R.ok(hit == null ? Map.of("level", "none", "category", "", "rule", "", "word", "")
                : Map.of("level", hit.level(), "category", hit.category(), "rule", hit.rule(), "word", hit.word()));
    }

    @GetMapping("/settings")
    public R<List<Settings.Item>> settings() {
        return R.ok(settings.all());
    }

    @PutMapping("/settings")
    public R<Void> updateSetting(@RequestBody SettingReq req) {
        if (req.name() == null || req.value() == null || !settings.set(req.name(), req.value())) {
            throw new BizException("要填一个不小于 0 的数");
        }
        return R.ok();
    }

    // ---------- 用户、方案切换 ----------

    @GetMapping("/users")
    public R<PageData<Map<String, Object>>> users(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
                                                  @RequestParam(required = false) String q, @RequestParam(required = false) String role) {
        LambdaQueryWrapper<User> where = Wrappers.<User>lambdaQuery().eq(role != null && !role.isBlank(), User::getRole, role)
                .and(q != null && !q.isBlank(), w -> w.like(User::getNickname, q).or().like(User::getUsername, q));
        long total = userMapper.selectCount(where);
        return R.ok(new PageData<>(total, userMapper.selectList(where.orderByDesc(User::getId).last(Pages.limit(page, size))).stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "username", u.getUsername(), "nickname", u.getNickname(),
                        "role", u.getRole(), "status", u.getStatus(), "createdAt", Times.millis(u.getCreatedAt()))).toList()));
    }

    @PostMapping("/users")
    public R<Void> createAgent(@RequestBody CreateUserReq req) {
        userService.create(req.username(), req.password(), req.nickname(), "agent");
        return R.ok();
    }

    @PutMapping("/users/{id}/status")
    public R<Void> setStatus(@PathVariable long id, @RequestBody StatusReq req) {
        if ("admin".equals(userService.get(id).getRole())) {
            throw new BizException("不能停用管理员");
        }
        userService.setStatus(id, req.status());
        if (req.status() == 0) {
            tokenService.removeAll(id);
            sockets.kick(id, "你的账号已被停用");
        }
        return R.ok();
    }

    @GetMapping("/versions")
    public R<List<VersionService.Item>> versions() {
        return R.ok(versionService.list());
    }

    @PutMapping("/versions")
    public R<Void> changeVersion(@RequestBody VersionReq req) {
        versionService.change(req.key(), req.version());
        return R.ok();
    }
}
