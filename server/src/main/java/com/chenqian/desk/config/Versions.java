package com.chenqian.desk.config;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 四个亮点当前各跑第几版。启动时读配置文件；管理端可以当场改，重启后回到配置文件的值 */
@Component
public class Versions {

    public static final List<String> KEYS = List.of("handoff", "kb", "learn", "cost");

    private final Map<String, Integer> current = new ConcurrentHashMap<>();

    public Versions(AppProps props) {
        for (String key : KEYS) {
            set(key, props.versions().getOrDefault(key, 3));
        }
    }

    public void set(String key, int version) {
        if (!KEYS.contains(key) || version < 1 || version > 3) {
            throw new IllegalArgumentException("没有这个版本：" + key + "=" + version);
        }
        current.put(key, version);
    }

    public Map<String, Integer> all() {
        return Map.copyOf(current);
    }

    public int handoff() { return current.get("handoff"); }

    public int kb() { return current.get("kb"); }

    public int learn() { return current.get("learn"); }

    public int cost() { return current.get("cost"); }
}
