package com.eldercare.module.ai.controller;

import com.eldercare.common.result.Result;
import com.eldercare.module.ai.client.LlmClient;
import com.eldercare.module.ai.config.AiConfigService;
import com.eldercare.module.ai.config.AiSettings;
import com.eldercare.module.ai.vector.ChromaClient;
import com.eldercare.module.ai.vector.OpenAiEmbeddingClient;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.dto.ConfigItemDTO;
import com.eldercare.module.system.service.SysConfigService;
import com.eldercare.module.system.support.AdminGuard;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端模型设置接口：配置读写、模型列表、分项探活与服务状态。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/ai")
@RequiredArgsConstructor
public class AiAdminController {

    private static final String AI_KEY_PREFIX = "ai.";
    private static final String PROVIDER_VENDOR = "vendor";
    private static final String V1_SUFFIX = "/v1";
    private static final int MAX_MODELS = 20;
    private static final int MAX_MESSAGE_LENGTH = 60;
    private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(5);

    private final SysConfigService sysConfigService;
    private final AiConfigService aiConfigService;
    private final LlmClient llmClient;
    private final OpenAiEmbeddingClient embeddingClient;
    private final ChromaClient chromaClient;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(PROBE_TIMEOUT)
            .build();

    /**
     * 读取全部 ai.* 配置项。
     */
    @GetMapping("/config")
    public Result<Map<String, Object>> config() {
        AdminGuard.check();
        Map<String, Object> data = new LinkedHashMap<>();
        sysConfigService.allValues().entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getKey().startsWith(AI_KEY_PREFIX))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> data.put(entry.getKey(), entry.getValue()));
        return Result.ok(data);
    }

    /**
     * 保存 ai.* 配置，保存后立即刷新配置缓存。
     */
    @PutMapping("/config")
    @OpLog(module = "模型设置", action = "保存模型配置")
    public Result<Integer> saveConfig(@RequestBody Map<String, String> body) {
        AdminGuard.check();
        List<ConfigItemDTO> items = new ArrayList<>();
        if (body != null) {
            for (Map.Entry<String, String> entry : body.entrySet()) {
                if (entry.getKey() == null || !entry.getKey().startsWith(AI_KEY_PREFIX)) {
                    continue;
                }
                ConfigItemDTO item = new ConfigItemDTO();
                item.setConfigKey(entry.getKey());
                item.setConfigValue(entry.getValue());
                items.add(item);
            }
        }
        int count = sysConfigService.batchSave(items);
        aiConfigService.invalidate();
        return Result.ok(count);
    }

    /**
     * 查询本地 Ollama 或厂商兼容接口可用模型，失败返回空列表。
     */
    @GetMapping("/models")
    public Result<List<String>> models(@RequestParam(value = "provider", required = false) String provider) {
        AdminGuard.check();
        AiSettings settings = aiConfigService.get();
        List<String> names = new ArrayList<>();
        if (PROVIDER_VENDOR.equalsIgnoreCase(provider)) {
            JsonNode root = getJson(stripTrailingSlash(settings.getBaseUrl()) + "/models", settings.getApiKey());
            if (root != null) {
                for (JsonNode node : root.path("data")) {
                    String id = node.path("id").asText("");
                    if (StringUtils.hasText(id)) {
                        names.add(id);
                    }
                }
            }
        } else {
            JsonNode root = getJson(ollamaRoot(settings.getBaseUrl()) + "/api/tags", null);
            if (root != null) {
                for (JsonNode node : root.path("models")) {
                    String name = node.path("name").asText("");
                    if (StringUtils.hasText(name)) {
                        names.add(name);
                    }
                }
            }
        }
        return Result.ok(names);
    }

    /**
     * 分项探活：对话模型、向量模型、ChromaDB 各自独立，互不影响。
     */
    @PostMapping("/test")
    public Result<Map<String, Object>> test() {
        AdminGuard.check();
        Map<String, Object> data = new LinkedHashMap<>();

        try {
            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> message = new LinkedHashMap<>();
            message.put("role", "user");
            message.put("content", "你好");
            messages.add(message);
            String answer = llmClient.chat(messages);
            data.put("llmOk", StringUtils.hasText(answer));
            data.put("llmMessage", abbreviate(answer));
        } catch (Exception e) {
            data.put("llmOk", false);
            data.put("llmMessage", abbreviate(e.getMessage()));
        }

        try {
            List<Double> vector = embeddingClient.embed("测试");
            data.put("embeddingOk", vector != null && !vector.isEmpty());
            data.put("embeddingDimension", vector == null ? 0 : vector.size());
        } catch (Exception e) {
            data.put("embeddingOk", false);
            data.put("embeddingDimension", 0);
        }

        try {
            boolean ok = chromaClient.heartbeat();
            data.put("chromaOk", ok);
            data.put("chromaCount", ok ? chromaClient.count() : 0);
        } catch (Exception e) {
            data.put("chromaOk", false);
            data.put("chromaCount", 0);
        }
        return Result.ok(data);
    }

    /**
     * 当前模型与向量服务状态。
     */
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        AdminGuard.check();
        AiSettings settings = aiConfigService.get();

        JsonNode tags = getJson(ollamaRoot(settings.getBaseUrl()) + "/api/tags", null);
        List<String> ollamaModels = new ArrayList<>();
        if (tags != null) {
            for (JsonNode node : tags.path("models")) {
                String name = node.path("name").asText("");
                if (StringUtils.hasText(name) && ollamaModels.size() < MAX_MODELS) {
                    ollamaModels.add(name);
                }
            }
        }
        ollamaModels.sort(Comparator.naturalOrder());

        boolean chromaOk = chromaClient.heartbeat();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("provider", settings.getProvider());
        data.put("chatModel", settings.getModel());
        data.put("chatBaseUrl", settings.getBaseUrl());
        data.put("vectorEnabled", settings.isVectorEnabled());
        data.put("embeddingModel", settings.getEmbeddingModel());
        data.put("ollamaOk", tags != null);
        data.put("ollamaModels", ollamaModels);
        data.put("chromaOk", chromaOk);
        data.put("chromaCount", chromaOk ? chromaClient.count() : 0);
        return Result.ok(data);
    }

    /**
     * 由对话模型 baseUrl 推导 Ollama 根地址，如 http://127.0.0.1:11434/v1 -> http://127.0.0.1:11434。
     */
    private String ollamaRoot(String baseUrl) {
        String url = stripTrailingSlash(baseUrl);
        if (url.endsWith(V1_SUFFIX)) {
            url = url.substring(0, url.length() - V1_SUFFIX.length());
        }
        return stripTrailingSlash(url);
    }

    private JsonNode getJson(String url, String apiKey) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(PROBE_TIMEOUT)
                    .GET();
            if (StringUtils.hasText(apiKey)) {
                builder.header("Authorization", "Bearer " + apiKey.trim());
            }
            HttpResponse<String> response = httpClient.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                return null;
            }
            return objectMapper.readTree(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.warn("请求模型服务失败，url={}，原因={}", url, e.getMessage());
            return null;
        }
    }

    private String abbreviate(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() <= MAX_MESSAGE_LENGTH
                ? trimmed : trimmed.substring(0, MAX_MESSAGE_LENGTH) + "…";
    }

    private String stripTrailingSlash(String url) {
        return url == null ? "" : url.replaceAll("/+$", "");
    }
}
