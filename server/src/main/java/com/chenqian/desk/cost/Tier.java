package com.chenqian.desk.cost;

/** 这一次该用什么来答 */
public enum Tier {
    /** 主力模型 */
    MAIN("main"),
    /** 便宜的模型 */
    CHEAP("cheap"),
    /** 不调模型，直接把资料原文给他 */
    NONE("none");

    public final String code;

    Tier(String code) {
        this.code = code;
    }
}
