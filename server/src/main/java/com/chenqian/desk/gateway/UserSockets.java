package com.chenqian.desk.gateway;

import com.chenqian.desk.common.Json;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import tools.jackson.databind.node.ObjectNode;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 谁连着。同一个人可以开好几个页面，消息每个页面都发 */
@Component
@RequiredArgsConstructor
public class UserSockets {

    private final Map<Long, Set<Conn>> byUser = new ConcurrentHashMap<>();

    void add(Conn c) {
        byUser.computeIfAbsent(c.getUserId(), k -> ConcurrentHashMap.newKeySet()).add(c);
    }

    void remove(Conn c) {
        byUser.computeIfPresent(c.getUserId(), (k, set) -> {
            set.remove(c);
            return set.isEmpty() ? null : set;
        });
    }

    Iterable<Conn> all() {
        return byUser.values().stream().flatMap(Set::stream).toList();
    }

    public void toUser(Long userId, ObjectNode frame) {
        if (userId != null) {
            TextMessage message = new TextMessage(frame.toString());
            byUser.getOrDefault(userId, Set.of()).forEach(c -> c.send(message));
        }
    }

    /** 店里所有在线的客服和管理员 */
    public void toStaff(ObjectNode frame) {
        TextMessage message = new TextMessage(frame.toString());
        for (Conn c : all()) {
            if (c.isStaff()) {
                c.send(message);
            }
        }
    }

    public void kick(long userId, String msg) {
        toUser(userId, Json.object().put("t", "kicked").put("msg", msg));
        byUser.getOrDefault(userId, Set.of()).forEach(c -> c.close(CloseStatus.POLICY_VIOLATION));
    }
}
