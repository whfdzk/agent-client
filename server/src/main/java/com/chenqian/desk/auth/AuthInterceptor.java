package com.chenqian.desk.auth;

import com.chenqian.desk.common.Json;
import com.chenqian.desk.common.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;

/** 每个接口进来先看登录没有；/api/admin 要管理员，/api/agent 要店里的人 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    static final String ATTR = "loginUser";

    private final TokenService tokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        LoginUser user = tokenService.find(bearer(request));
        request.setAttribute(ATTR, user);
        if (user == null) {
            boolean guestOk = handler instanceof HandlerMethod m && m.hasMethodAnnotation(Guest.class);
            return guestOk || reject(response, 401, "请先登录");
        }
        // 看 Spring 最后对上的是哪个接口，不看地址栏里原样的那串字。
        // /api/%61dmin/x、/api/admin;a=1/x 和 /api/admin/x 是同一个接口，按原样的字判断就漏过去了
        String path = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        if ((path.startsWith("/api/admin") && !user.admin()) || (path.startsWith("/api/agent") && !user.staff())) {
            return reject(response, 403, "没有权限");
        }
        return true;
    }

    public static String bearer(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        return header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
    }

    private boolean reject(HttpServletResponse response, int status, String msg) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(Json.write(R.fail(status, msg)));
        return false;
    }
}
