package com.chenqian.desk.kb;

/** 把一段话变成一串数字，意思相近的话，数字也相近。换成别家的向量模型，只要再写一个实现 */
public interface Embedder {

    /** 名字会存在每一块旁边。名字变了，说明以前算的都不能用了，要重新算 */
    String name();

    /** 长度固定，而且已经归一化：两个向量相乘再加起来，就是它们有多像，1 是一模一样 */
    float[] embed(String text);
}
