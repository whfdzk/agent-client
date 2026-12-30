package com.chenqian.desk.auth;

/** 当前登录的人 */
public record LoginUser(long userId, String nickname, String role) {

    public boolean admin() {
        return "admin".equals(role);
    }

    /** 店里的人：客服和管理员 */
    public boolean staff() {
        return admin() || "agent".equals(role);
    }
}
