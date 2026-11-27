package com.eldercare.module.ai.config;

import com.eldercare.module.system.service.SysConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 模型配置服务。
 * <p>把 sys_config 中的 ai.* 键值映射为 {@link AiSettings}，并做 30 秒内存缓存；
 * 保存配置后调用 {@link #invalidate()} 可立即生效。</p>
 */
@Slf4j
@Component
public class AiConfigService {

    private static final long CACHE_TTL_MILLIS = 30_000L;

    private final SysConfigService sysConfigService;

    private volatile AiSettings snapshot;
    private volatile long expireAt;

    public AiConfigService(SysConfigService sysConfigService) {
        this.sysConfigService = sysConfigService;
    }

    /**
     * 获取当前模型配置，缓存过期后重新读取。
     */
    public AiSettings get() {
        AiSettings current = snapshot;
        if (current != null && System.currentTimeMillis() < expireAt) {
            return current;
        }
        synchronized (this) {
            current = snapshot;
            if (current != null && System.currentTimeMillis() < expireAt) {
                return current;
            }
            AiSettings loaded = load();
            snapshot = loaded;
            expireAt = System.currentTimeMillis() + CACHE_TTL_MILLIS;
            return loaded;
        }
    }

    /**
     * 清空缓存，下次读取立即生效。
     */
    public void invalidate() {
        snapshot = null;
        expireAt = 0L;
    }

    private AiSettings load() {
        AiSettings settings = new AiSettings();
        Map<String, String> values;
        try {
            values = sysConfigService.allValues();
        } catch (Exception e) {
            log.warn("读取模型配置失败，使用默认值：{}", e.getMessage());
            return settings;
        }
        settings.setProvider(text(values, "ai.provider", settings.getProvider()));
        settings.setBaseUrl(text(values, "ai.base_url", settings.getBaseUrl()));
        settings.setApiKey(text(values, "ai.api_key", settings.getApiKey()));
        settings.setModel(text(values, "ai.model", settings.getModel()));
        settings.setTimeoutMs(number(values, "ai.timeout_ms", settings.getTimeoutMs()));
        settings.setTemperature(decimal(values, "ai.temperature", settings.getTemperature()));
        settings.setEmbeddingProvider(text(values, "ai.embedding_provider", settings.getEmbeddingProvider()));
        settings.setEmbeddingBaseUrl(text(values, "ai.embedding_base_url", settings.getEmbeddingBaseUrl()));
        settings.setEmbeddingApiKey(text(values, "ai.embedding_api_key", settings.getEmbeddingApiKey()));
        settings.setEmbeddingModel(text(values, "ai.embedding_model", settings.getEmbeddingModel()));
        settings.setVectorEnabled(bool(values, "ai.vector_enabled", settings.isVectorEnabled()));
        settings.setChromaUrl(text(values, "ai.chroma_url", settings.getChromaUrl()));
        settings.setChromaCollection(text(values, "ai.chroma_collection", settings.getChromaCollection()));
        settings.setSimilarityThreshold(decimal(values, "ai.similarity_threshold", settings.getSimilarityThreshold()));
        settings.setTopK(integer(values, "ai.top_k", settings.getTopK()));
        return settings;
    }

    private String text(Map<String, String> values, String key, String defaultValue) {
        String value = values.get(key);
        return value == null ? defaultValue : value.trim();
    }

    private long number(Map<String, String> values, String key, long defaultValue) {
        String value = values.get(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private int integer(Map<String, String> values, String key, int defaultValue) {
        String value = values.get(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private double decimal(Map<String, String> values, String key, double defaultValue) {
        String value = values.get(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private boolean bool(Map<String, String> values, String key, boolean defaultValue) {
        String value = values.get(key);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase();
        if ("true".equals(normalized) || "1".equals(normalized) || "yes".equals(normalized)) {
            return true;
        }
        if ("false".equals(normalized) || "0".equals(normalized) || "no".equals(normalized)) {
            return false;
        }
        return defaultValue;
    }
}
