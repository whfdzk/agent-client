package com.chenqian.desk.gateway;

import lombok.Getter;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/** 一条已经登录的长连接 */
@Getter
class Conn {

    private final WebSocketSession socket;
    private final long userId;
    private final boolean staff;
    private volatile long lastSeen = System.currentTimeMillis();

    Conn(WebSocketSession socket, long userId, boolean staff) {
        this.socket = socket;
        this.userId = userId;
        this.staff = staff;
    }

    void touch() {
        lastSeen = System.currentTimeMillis();
    }

    void send(TextMessage message) {
        try {
            if (socket.isOpen()) {
                socket.sendMessage(message);
            }
        } catch (Exception e) {
            close(CloseStatus.SESSION_NOT_RELIABLE); // 太慢或者断了，关掉，它会自己重连再补
        }
    }

    void close(CloseStatus status) {
        try {
            socket.close(status);
        } catch (IOException | IllegalStateException e) {
            // 已经关了
        }
    }
}
