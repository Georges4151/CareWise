package com.eldercare.module.ai.config;

import lombok.Data;

/**
 * 模型与向量检索配置快照，字段默认值与 sys_config 初始值保持一致。
 */
@Data
public class AiSettings {

    /** 模型提供方 local/vendor */
    private String provider = "local";

    /** 对话模型兼容接口地址 */
    private String baseUrl = "http://127.0.0.1:11434/v1";

    /** 对话模型访问密钥，本地 Ollama 可为任意非空值或空 */
    private String apiKey = "ollama";

    /** 对话模型名称 */
    private String model = "qwen2.5:3b";

    /** 单次调用超时（毫秒） */
    private long timeoutMs = 60000L;

    /** 对话温度 */
    private double temperature = 0.3D;

    /** 向量模型提供方 local/vendor */
    private String embeddingProvider = "local";

    /** 向量模型兼容接口地址 */
    private String embeddingBaseUrl = "http://127.0.0.1:11434/v1";

    /** 向量模型访问密钥 */
    private String embeddingApiKey = "ollama";

    /** 向量模型名称 */
    private String embeddingModel = "bge-m3";

    /** 是否启用向量检索 */
    private boolean vectorEnabled = true;

    /** ChromaDB 服务地址 */
    private String chromaUrl = "http://127.0.0.1:8000";

    /** ChromaDB 集合名称 */
    private String chromaCollection = "qa_knowledge";

    /** 向量余弦相似度下限 */
    private double similarityThreshold = 0.45D;

    /** 送入 Prompt 的片段数 */
    private int topK = 5;
}
