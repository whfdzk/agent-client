package com.chenqian.desk.common;

/** 所有接口统一的返回外壳 */
public record R<T>(int code, String msg, T data) {

    public static <T> R<T> ok(T data) {
        return new R<>(0, "ok", data);
    }

    public static R<Void> ok() {
        return new R<>(0, "ok", null);
    }

    public static R<Void> fail(int code, String msg) {
        return new R<>(code, msg, null);
    }
}
