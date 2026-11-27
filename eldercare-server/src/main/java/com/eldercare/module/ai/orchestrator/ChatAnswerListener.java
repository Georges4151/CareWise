package com.eldercare.module.ai.orchestrator;

import java.util.List;

/**
 * 问答流式回调。
 * <p>由上层实现（SSE 推送），实现方在连接断开时可抛出
 * {@link com.eldercare.module.ai.client.StreamAbortedException} 中止生成。</p>
 */
public interface ChatAnswerListener {

    /**
     * 推送元信息：助手消息ID与引用来源。
     */
    void onMeta(Long messageId, List<Long> knowledgeIds, List<Long> policyIds);

    /**
     * 推送一段回答文本。
     */
    void onDelta(String text);
}
