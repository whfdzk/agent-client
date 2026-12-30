package com.chenqian.desk.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 管理员能在页面上改的数，存在 kf_setting 表里，内存里放一份 */
@Component
@RequiredArgsConstructor
public class Settings {

    public static final String ENOUGH = "handoff.enough";
    public static final String BAD_LIMIT = "handoff.badLimit";
    public static final String TOP_K = "kb.topK";
    public static final String CONTEXT_TOKENS = "kb.contextTokens";
    public static final String MINUTE_LIMIT = "cost.minuteLimit";
    public static final String DAILY_COUNT = "cost.dailyCount";
    public static final String SOFT_TOKENS = "cost.softTokens";
    public static final String HARD_TOKENS = "cost.hardTokens";
    public static final String SHOP_TOKENS = "cost.shopTokens";

    public record Item(String name, String value, String note) {}

    @Mapper
    public interface SettingMapper {
        @Select("SELECT name, value, note FROM kf_setting ORDER BY name")
        List<Map<String, String>> all();

        @Insert("INSERT INTO kf_setting (name, value) VALUES (#{name}, #{value}) ON DUPLICATE KEY UPDATE value = #{value}")
        int save(@Param("name") String name, @Param("value") String value);
    }

    private final SettingMapper mapper;
    private final Map<String, Item> items = new ConcurrentHashMap<>();

    @PostConstruct
    void load() {
        mapper.all().forEach(r -> items.put(r.get("name"), new Item(r.get("name"), r.get("value"), r.get("note"))));
    }

    public List<Item> all() {
        return items.values().stream().sorted((a, b) -> a.name.compareTo(b.name)).toList();
    }

    /** 没有这个名字、不是正数，都不让存 */
    public boolean set(String name, String value) {
        Item old = items.get(name);
        if (old == null || !isPositive(value)) {
            return false;
        }
        mapper.save(name, value.trim());
        items.put(name, new Item(name, value.trim(), old.note));
        return true;
    }

    private boolean isPositive(String value) {
        try {
            double v = Double.parseDouble(value.trim());
            return v >= 0 && v < 1e12;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public double number(String name) {
        Item item = items.get(name);
        if (item == null) {
            throw new IllegalStateException("缺少设置 " + name + "，请重新导入 sql/02-data.sql");
        }
        return Double.parseDouble(item.value);
    }

    public int integer(String name) {
        return (int) number(name);
    }
}
