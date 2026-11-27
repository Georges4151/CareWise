package com.eldercare.module.ai.client;

/**
 * 流式推送中止异常。
 * <p>客户端断开或推送失败时由回调抛出，编排器捕获后保留已生成内容并停止推送。</p>
 */
public class StreamAbortedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public StreamAbortedException(String message) {
        super(message);
    }

    public StreamAbortedException(String message, Throwable cause) {
        super(message, cause);
    }
}
