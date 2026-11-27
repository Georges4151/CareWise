package com.eldercare.module.ai.client.impl;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.ai.client.LlmClient;
import com.eldercare.module.ai.client.StreamAbortedException;
import com.eldercare.module.ai.config.AiConfigService;
import com.eldercare.module.ai.config.AiSettings;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * OpenAI 兼容协议的大模型客户端，基于 JDK HttpClient 实现。
 * <p>地址、密钥、模型、超时与温度均从 sys_config 的 ai.* 读取，支持本地 Ollama 与厂商服务切换。
 * 非 200、解析失败、超时统一抛出 AI_UNAVAILABLE，由调用方走降级分支。</p>
 */
@Slf4j
@Component
public class OpenAiLlmClient implements LlmClient {

    private static final String ROLE_SYSTEM = "system";
    private static final String DATA_PREFIX = "data:";
    private static final String DONE = "[DONE]";
    private static final String CHAT_PATH = "/chat/completions";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(60);

    private final ObjectMapper objectMapper;
    private final AiConfigService aiConfigService;
    private final HttpClient httpClient;

    public OpenAiLlmClient(ObjectMapper objectMapper, AiConfigService aiConfigService) {
        this.objectMapper = objectMapper;
        this.aiConfigService = aiConfigService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    @Override
    public boolean available() {
        AiSettings settings = aiConfigService.get();
        return StringUtils.hasText(settings.getBaseUrl()) && StringUtils.hasText(settings.getModel());
    }

    @Override
    public String chat(List<Map<String, String>> messages) {
        HttpRequest request = buildRequest(messages, false);
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                log.warn("大模型非流式调用失败，状态码={}，响应={}", response.statusCode(), response.body());
                throw new BizException(ResultCode.AI_UNAVAILABLE);
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.isNull() || !StringUtils.hasText(content.asText())) {
                throw new BizException(ResultCode.AI_UNAVAILABLE);
            }
            return content.asText();
        } catch (BizException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(ResultCode.AI_UNAVAILABLE, "智能服务调用被中断");
        } catch (Exception e) {
            log.warn("大模型非流式调用异常：{}", e.getMessage());
            throw new BizException(ResultCode.AI_UNAVAILABLE);
        }
    }

    @Override
    public String streamChat(List<Map<String, String>> messages, Consumer<String> onDelta) {
        if (!available()) {
            throw new BizException(ResultCode.AI_UNAVAILABLE);
        }
        HttpRequest request = buildRequest(messages, true);
        StringBuilder full = new StringBuilder();
        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                String errorBody;
                try (InputStream body = response.body()) {
                    errorBody = new String(body.readAllBytes(), StandardCharsets.UTF_8);
                }
                log.warn("大模型流式调用失败，状态码={}，响应={}", response.statusCode(), errorBody);
                throw new BizException(ResultCode.AI_UNAVAILABLE);
            }
            try (InputStream body = response.body();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith(DATA_PREFIX)) {
                        continue;
                    }
                    String data = line.substring(DATA_PREFIX.length()).trim();
                    if (DONE.equals(data)) {
                        break;
                    }
                    if (!StringUtils.hasText(data)) {
                        continue;
                    }
                    JsonNode content = objectMapper.readTree(data)
                            .path("choices").path(0).path("delta").path("content");
                    if (content.isMissingNode() || content.isNull()) {
                        continue;
                    }
                    String text = content.asText();
                    if (StringUtils.hasText(text)) {
                        full.append(text);
                        onDelta.accept(text);
                    }
                }
            }
            return full.toString();
        } catch (StreamAbortedException e) {
            throw e;
        } catch (BizException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(ResultCode.AI_UNAVAILABLE, "智能服务调用被中断");
        } catch (Exception e) {
            log.warn("大模型流式调用异常：{}", e.getMessage());
            throw new BizException(ResultCode.AI_UNAVAILABLE);
        }
    }

    private HttpRequest buildRequest(List<Map<String, String>> messages, boolean stream) {
        AiSettings settings = aiConfigService.get();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", settings.getModel());
        body.put("messages", messages);
        body.put("temperature", settings.getTemperature());
        body.put("stream", stream);
        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new BizException(ResultCode.AI_UNAVAILABLE);
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(stripTrailingSlash(settings.getBaseUrl()) + CHAT_PATH))
                .timeout(Duration.ofMillis(settings.getTimeoutMs()))
                .header("Content-Type", "application/json");
        if (StringUtils.hasText(settings.getApiKey())) {
            builder.header("Authorization", "Bearer " + settings.getApiKey().trim());
        }
        return builder.POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build();
    }

    private String stripTrailingSlash(String url) {
        return url == null ? "" : url.replaceAll("/+$", "");
    }
}
