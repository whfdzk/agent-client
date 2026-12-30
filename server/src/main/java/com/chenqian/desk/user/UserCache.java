package com.chenqian.desk.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 昵称的本地缓存。工单、对话到处都要显示名字，不能每次都查库 */
@Component
@RequiredArgsConstructor
public class UserCache {

    private static final int MAX = 20000;

    private final UserMapper userMapper;
    private final Map<Long, String> names = new ConcurrentHashMap<>();

    public Map<Long, String> names(Collection<Long> ids) {
        Map<Long, String> found = new HashMap<>();
        List<Long> missing = new ArrayList<>();
        for (Long id : ids) {
            String name = names.get(id);
            if (name != null) {
                found.put(id, name);
            } else {
                missing.add(id);
            }
        }
        if (!missing.isEmpty()) {
            for (User u : userMapper.selectByIds(missing)) {
                found.put(u.getId(), u.getNickname());
                if (names.size() < MAX) {
                    names.put(u.getId(), u.getNickname());
                }
            }
        }
        return found;
    }

    public String name(long id) {
        return names(List.of(id)).getOrDefault(id, "已注销");
    }
}
