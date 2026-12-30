package com.chenqian.desk.gateway;

import com.chenqian.desk.auth.LoginUser;
import com.chenqian.desk.auth.TokenService;
import com.chenqian.desk.common.Json;
import com.chenqian.desk.config.AppProps;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 长连接只用来往下推。发消息、接单这些都走普通接口，出错了好告诉用户 */
@Component
@RequiredArgsConstructor
public class DeskSocketHandler extends TextWebSocketHandler {

    private static final String CONN = "conn";

    private final TokenService tokenService;
    private final UserSockets sockets;
    private final AppProps props;
    private final Map<WebSocketSession, Long> waiting = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession socket) {
        waiting.put(socket, System.currentTimeMillis());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession socket, CloseStatus status) {
        waiting.remove(socket);
        Conn c = (Conn) socket.getAttributes().get(CONN);
        if (c != null) {
            sockets.remove(c);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession socket, TextMessage message) throws IOException {
        JsonNode f;
        try {
            f = Json.tree(message.getPayload());
        } catch (Exception e) {
            socket.close(CloseStatus.BAD_DATA);
            return;
        }
        Conn c = (Conn) socket.getAttributes().get(CONN);
        if (c == null) {
            auth(socket, f);
            return;
        }
        c.touch();
        if ("ping".equals(f.path("t").asString(""))) {
            c.send(new TextMessage("{\"t\":\"pong\"}"));
        }
    }

    private void auth(WebSocketSession socket, JsonNode f) throws IOException {
        LoginUser user = "auth".equals(f.path("t").asString("")) ? tokenService.find(f.path("token").asString("")) : null;
        if (user == null) {
            socket.sendMessage(new TextMessage("{\"t\":\"auth-fail\",\"msg\":\"登录已失效，请重新登录\"}"));
            socket.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        waiting.remove(socket);
        // 好几个线程可能同时往一条连接上写，这个包装会排好队；对方太慢，攒到 512 KB 还发不完就断开
        Conn c = new Conn(new ConcurrentWebSocketSessionDecorator(socket, 5000, 512 * 1024), user.userId(), user.staff());
        socket.getAttributes().put(CONN, c);
        sockets.add(c);
        c.send(new TextMessage(Json.object().put("t", "ready").put("userId", user.userId()).put("role", user.role())
                .put("heartbeatSeconds", props.gateway().heartbeatSeconds()).toString()));
    }

    @Scheduled(fixedDelay = 3000)
    public void closeDead() {
        long now = System.currentTimeMillis();
        waiting.forEach((socket, at) -> {
            if (now - at > 5000) {
                waiting.remove(socket);
                closeQuietly(socket);
            }
        });
        // 三个心跳周期没动静：网线拔了、手机没电了，系统不会告诉我们，只能靠心跳发现
        for (Conn c : sockets.all()) {
            if (now - c.getLastSeen() > props.gateway().heartbeatSeconds() * 3000L) {
                c.close(CloseStatus.SESSION_NOT_RELIABLE);
            }
        }
    }

    private void closeQuietly(WebSocketSession socket) {
        try {
            socket.close(CloseStatus.POLICY_VIOLATION);
        } catch (IOException e) {
            // 已经断了
        }
    }
}
