package com.chenqian.desk.auth;

import com.chenqian.desk.common.BizException;
import com.chenqian.desk.common.R;
import com.chenqian.desk.config.AppProps;
import com.chenqian.desk.config.Versions;
import com.chenqian.desk.user.User;
import com.chenqian.desk.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private static final int MAX_FAILS = 10;
    private static final List<String> QUICK = List.of("我的快递到哪了", "买了不喜欢能退吗", "空气炸锅怎么清洗", "保修多久", "怎么开发票");

    private final UserService userService;
    private final TokenService tokenService;
    private final StringRedisTemplate redis;
    private final Versions versions;
    private final AppProps props;

    public record LoginReq(String username, String password) {}

    public record RegisterReq(String username, String password, String nickname) {}

    public record UserVO(long id, String username, String nickname, String role) {}

    public record LoginRes(String token, UserVO user) {}

    /** 前端启动时先问一声：现在跑的是第几版，是不是演示模式 */
    @Guest
    @GetMapping("/client-config")
    public R<Map<String, Object>> clientConfig() {
        return R.ok(Map.of("versions", versions.all(), "aiDemo", !props.ai().ready(), "shopName", props.shopName(),
                "botName", props.botName(), "quickQuestions", QUICK, "heartbeatSeconds", props.gateway().heartbeatSeconds()));
    }

    @Guest
    @PostMapping("/auth/login")
    public R<LoginRes> login(@RequestBody LoginReq req) {
        // 五分钟内错十次就先别试了，防止有人拿密码本一个个猜
        String failKey = "kf:login-fail:" + req.username();
        String fails = redis.opsForValue().get(failKey);
        if (fails != null && Integer.parseInt(fails) >= MAX_FAILS) {
            throw new BizException("密码错太多次了，过五分钟再试");
        }
        User user = userService.checkPassword(req.username(), req.password());
        if (user == null) {
            redis.opsForValue().increment(failKey);
            redis.expire(failKey, Duration.ofMinutes(5));
            throw new BizException("账号或密码不对");
        }
        if (user.getStatus() == 0) {
            throw new BizException("这个账号已被停用");
        }
        redis.delete(failKey);
        return R.ok(issue(user));
    }

    @Guest
    @PostMapping("/auth/register")
    public R<LoginRes> register(@RequestBody RegisterReq req) {
        return R.ok(issue(userService.create(req.username(), req.password(), req.nickname(), "customer")));
    }

    @PostMapping("/auth/logout")
    public R<Void> logout(LoginUser me, HttpServletRequest request) {
        tokenService.remove(AuthInterceptor.bearer(request), me.userId());
        return R.ok();
    }

    @GetMapping("/me")
    public R<UserVO> me(LoginUser me) {
        return R.ok(vo(userService.get(me.userId())));
    }

    private LoginRes issue(User user) {
        return new LoginRes(tokenService.create(new LoginUser(user.getId(), user.getNickname(), user.getRole())), vo(user));
    }

    private UserVO vo(User u) {
        return new UserVO(u.getId(), u.getUsername(), u.getNickname(), u.getRole());
    }
}
