package com.chenqian.desk.common;

import lombok.Getter;

/** 业务上不允许的事，msg 直接给用户看 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String msg) {
        this(1000, msg);
    }

    public BizException(int code, String msg) {
        // 后两个参数：不收集调用栈。这类异常是正常流程的一部分，省掉收集栈的开销
        super(msg, null, false, false);
        this.code = code;
    }
}
