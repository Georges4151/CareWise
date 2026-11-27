package com.eldercare.module.ai.client;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 大模型客户端抽象。
 * <p>消息结构统一为 {"role":"system|user|assistant","content":"..."}。</p>
 */
public interface LlmClient {

    /**
     * 当前配置是否可用（api-key 非空）。
     */
    boolean available();

    /**
     * 非流式调用，返回完整回答。
     */
    String chat(List<Map<String, String>> messages);

    /**
     * 流式调用，逐段回调 onDelta，返回累计的完整回答。
     */
    String streamChat(List<Map<String, String>> messages, Consumer<String> onDelta);
}
