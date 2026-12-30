package com.chenqian.desk.learn;

import java.util.regex.Pattern;

/**
 * 把电话、单号、邮箱这些抹掉再交给模型、再进知识库。
 * 知识库所有顾客都能看到，不能指望模型记得去掉，也不能指望审核的人每次都看得出来。
 */
final class Privacy {

    private static final Pattern PHONE = Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)");
    private static final Pattern LONG_NUMBER = Pattern.compile("[A-Za-z]{0,4}\\d{8,}");
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+");

    private Privacy() {}

    static String clean(String text) {
        String t = EMAIL.matcher(text).replaceAll("（邮箱）");
        t = PHONE.matcher(t).replaceAll("（电话）");
        return LONG_NUMBER.matcher(t).replaceAll("（单号）");
    }
}
