package com.chenqian.desk.ai;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** 大模型。有两个实现：真的，和没配密钥时用的假的 */
public interface ChatModel {

    record Msg(String role, String content) {}

    /** 用了多少 token。estimated 表示是我们自己估的，不是模型告诉的 */
    record Usage(int prompt, int completion, boolean estimated) {}

    /** 一边生成一边把新出来的字交给 onText；stopped 变成 true 就赶紧停。model 是用哪个模型 */
    Usage stream(String model, List<Msg> messages, Consumer<String> onText, BooleanSupplier stopped);
}
