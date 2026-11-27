package com.eldercare.module.ai.vector;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.ai.config.AiConfigService;
import com.eldercare.module.ai.config.AiSettings;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容协议的向量化客户端，支持本地 Ollama（bge-m3）与厂商 embedding 服务。
 */
@Slf4j
@Component
public class OpenAiEmbeddingClient {

    private static final String EMBEDDINGS_PATH = "/embeddings";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(60);

    private final ObjectMapper objectMapper;
    private final AiConfigService aiConfigService;
    private final HttpClient httpClient;

    public OpenAiEmbeddingClient(ObjectMapper objectMapper, AiConfigService aiConfigService) {
        this.objectMapper = objectMapper;
        this.aiConfigService = aiConfigService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    /**
     * 向量服务是否已配置（地址与模型非空）。
     */
    public boolean available() {
        AiSettings settings = aiConfigService.get();
        return StringUtils.hasText(settings.getEmbeddingBaseUrl())
                && StringUtils.hasText(settings.getEmbeddingModel());
    }

    /**
     * 文本向量化，失败时抛出 AI_UNAVAILABLE。
     */
    public List<Double> embed(String text) {
        AiSettings settings = aiConfigService.get();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", settings.getEmbeddingModel());
        body.put("input", text);
        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new BizException(ResultCode.AI_UNAVAILABLE);
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(stripTrailingSlash(settings.getEmbeddingBaseUrl()) + EMBEDDINGS_PATH))
                .timeout(Duration.ofMillis(settings.getTimeoutMs()))
                .header("Content-Type", "application/json");
        if (StringUtils.hasText(settings.getEmbeddingApiKey())) {
            builder.header("Authorization", "Bearer " + settings.getEmbeddingApiKey().trim());
        }
        HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build();

        try {
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                log.warn("向量化调用失败，状态码={}，响应={}", response.statusCode(), response.body());
                throw new BizException(ResultCode.AI_UNAVAILABLE);
            }
            JsonNode embedding = objectMapper.readTree(response.body())
                    .path("data").path(0).path("embedding");
            if (!embedding.isArray() || embedding.isEmpty()) {
                throw new BizException(ResultCode.AI_UNAVAILABLE);
            }
            List<Double> vector = new ArrayList<>(embedding.size());
            for (JsonNode item : embedding) {
                vector.add(item.asDouble());
            }
            return vector;
        } catch (BizException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(ResultCode.AI_UNAVAILABLE, "向量化调用被中断");
        } catch (Exception e) {
            log.warn("向量化调用异常：{}", e.getMessage());
            throw new BizException(ResultCode.AI_UNAVAILABLE);
        }
    }

    private String stripTrailingSlash(String url) {
        return url == null ? "" : url.replaceAll("/+$", "");
    }
}
