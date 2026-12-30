package com.chenqian.desk.shop;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 看一句话里说的是哪个商品。顾客不会打全名，“空气炸锅”常常只说“炸锅”。
 * 所以取名字的后半截（炸锅）和前半截（扫地机），只要在所有商品里是独一份的，就能认出来。
 * 中间的不取：“热水”也在“电热水壶”里，可“能用热水洗吗”说的不是水壶。
 */
@Component
@RequiredArgsConstructor
public class ProductNames {

    private final ProductMapper mapper;
    private Map<String, Long> aliases = Map.of();

    @PostConstruct
    void load() {
        Map<String, Set<Long>> owners = new HashMap<>();
        for (Product p : mapper.selectList(null)) {
            String name = p.getName();
            for (int from = 0; from < name.length(); from++) {
                for (int to = from + 2; to <= name.length(); to++) {
                    boolean tail = to == name.length();
                    boolean head = from == 0 && to >= 3;
                    if (tail || head) {
                        owners.computeIfAbsent(name.substring(from, to), k -> new HashSet<>()).add(p.getId());
                    }
                }
            }
            owners.computeIfAbsent(p.getModel().toLowerCase(), k -> new HashSet<>()).add(p.getId());
        }
        Map<String, Long> result = new HashMap<>();
        owners.forEach((alias, ids) -> {
            if (ids.size() == 1) {
                result.put(alias, ids.iterator().next());
            }
        });
        aliases = result;
    }

    public Set<Long> mentioned(String text) {
        String t = text.toLowerCase();
        Set<Long> found = new HashSet<>();
        aliases.forEach((alias, id) -> {
            if (t.contains(alias)) {
                found.add(id);
            }
        });
        return found;
    }
}
