package com.eldercare.module.ai.vector;

import com.eldercare.module.ai.config.AiConfigService;
import com.eldercare.module.ai.config.AiSettings;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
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
 * ChromaDB v2 API 客户端，基于 JDK HttpClient 实现。
 * <p>集合 ID 按集合名缓存，配置切换集合名时自动刷新。</p>
 */
@Slf4j
@Component
public class ChromaClient {

    private static final String COLLECTIONS_PATH =
            "/api/v2/tenants/default_tenant/databases/default_database/collections";
    private static final String HEARTBEAT_PATH = "/api/v2/heartbeat";
    private static final String DEFAULT_COLLECTION = "qa_knowledge";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final ObjectMapper objectMapper;
    private final AiConfigService aiConfigService;
    private final HttpClient httpClient;

    private volatile String cachedCollectionId;
    private volatile String cachedCollectionName;

    public ChromaClient(ObjectMapper objectMapper, AiConfigService aiConfigService) {
        this.objectMapper = objectMapper;
        this.aiConfigService = aiConfigService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    /**
     * 获取集合 ID，不存在时按余弦距离创建。
     */
    public String ensureCollectionId() {
        AiSettings settings = aiConfigService.get();
        String name = StringUtils.hasText(settings.getChromaCollection())
                ? settings.getChromaCollection().trim() : DEFAULT_COLLECTION;
        String cachedId = cachedCollectionId;
        if (cachedId != null && name.equals(cachedCollectionName)) {
            return cachedId;
        }
        synchronized (this) {
            cachedId = cachedCollectionId;
            if (cachedId != null && name.equals(cachedCollectionName)) {
                return cachedId;
            }
            String id = resolveCollectionId(name);
            cachedCollectionId = id;
            cachedCollectionName = name;
            return id;
        }
    }

    /**
     * 写入或更新一条向量。
     */
    public void upsert(String id, List<Double> embedding, String document, Integer knowledgeId) {
        String collectionId = ensureCollectionId();
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("knowledge_id", knowledgeId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ids", List.of(id));
        body.put("embeddings", List.of(embedding));
        body.put("documents", List.of(document == null ? "" : document));
        body.put("metadatas", List.of(metadata));

        HttpResponse<String> response = execute(post(collectionBase() + "/" + collectionId + "/upsert", body));
        if (response.statusCode() >= 300) {
            throw new IllegalStateException("ChromaDB 写入失败，状态码=" + response.statusCode());
        }
    }

    /**
     * 向量检索，集合不存在或无数据时返回空列表。
     */
    public List<VectorHit> query(List<Double> embedding, int nResults) {
        List<VectorHit> hits = new ArrayList<>();
        if (embedding == null || embedding.isEmpty()) {
            return hits;
        }
        try {
            String collectionId = ensureCollectionId();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("query_embeddings", List.of(embedding));
            body.put("n_results", Math.max(1, nResults));
            body.put("include", List.of("distances", "metadatas", "documents"));

            HttpResponse<String> response = execute(
                    post(collectionBase() + "/" + collectionId + "/query", body));
            if (response.statusCode() != 200) {
                log.warn("ChromaDB 检索返回非 200，状态码={}", response.statusCode());
                return hits;
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode ids = root.path("ids").path(0);
            JsonNode distances = root.path("distances").path(0);
            JsonNode metadatas = root.path("metadatas").path(0);
            JsonNode documents = root.path("documents").path(0);
            for (int i = 0; i < ids.size(); i++) {
                VectorHit hit = new VectorHit();
                hit.setId(ids.get(i).asText(null));
                if (i < distances.size()) {
                    hit.setDistance(distances.get(i).asDouble(0D));
                }
                if (i < metadatas.size()) {
                    JsonNode metadata = metadatas.get(i);
                    if (metadata != null && metadata.isObject() && metadata.hasNonNull("knowledge_id")) {
                        hit.setKnowledgeId(metadata.path("knowledge_id").asLong());
                    }
                }
                if (i < documents.size() && documents.get(i).isTextual()) {
                    hit.setDocument(documents.get(i).asText());
                }
                hits.add(hit);
            }
            return hits;
        } catch (Exception e) {
            log.warn("ChromaDB 检索失败：{}", e.getMessage());
            return hits;
        }
    }

    /**
     * 删除一条向量。
     */
    public void delete(String id) {
        String collectionId = ensureCollectionId();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ids", List.of(id));
        HttpResponse<String> response = execute(post(collectionBase() + "/" + collectionId + "/delete", body));
        if (response.statusCode() >= 300) {
            throw new IllegalStateException("ChromaDB 删除失败，状态码=" + response.statusCode());
        }
    }

    /**
     * 集合内向量条数，异常或集合不存在时返回 0。
     */
    public int count() {
        try {
            String collectionId = ensureCollectionId();
            HttpResponse<String> response = execute(get(collectionBase() + "/" + collectionId + "/count"));
            if (response.statusCode() != 200) {
                return 0;
            }
            String body = response.body();
            return StringUtils.hasText(body) ? Integer.parseInt(body.trim()) : 0;
        } catch (Exception e) {
            log.warn("ChromaDB 统计条数失败：{}", e.getMessage());
            return 0;
        }
    }

    /**
     * 服务健康检查，200 即视为可用。
     */
    public boolean heartbeat() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(stripTrailingSlash(chromaRoot()) + HEARTBEAT_PATH))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = execute(request);
            return response.statusCode() == 200;
        } catch (Exception e) {
            log.warn("ChromaDB 健康检查失败：{}", e.getMessage());
            return false;
        }
    }

    private String resolveCollectionId(String name) {
        String base = collectionBase();
        try {
            String url = base + "?name=" + URLEncoder.encode(name, StandardCharsets.UTF_8) + "&limit=1";
            HttpResponse<String> response = execute(get(url));
            if (response.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(response.body());
                if (root.isArray() && !root.isEmpty()) {
                    String id = root.get(0).path("id").asText(null);
                    if (StringUtils.hasText(id)) {
                        return id;
                    }
                } else if (root.isObject() && root.hasNonNull("id")) {
                    return root.path("id").asText();
                }
            }
        } catch (Exception e) {
            log.warn("查询 ChromaDB 集合失败，尝试创建：{}", e.getMessage());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("get_or_create", true);
        body.put("configuration", Map.of("hnsw", Map.of("space", "cosine")));
        HttpResponse<String> response = execute(post(base, body));
        if (response.statusCode() >= 300) {
            throw new IllegalStateException("创建 ChromaDB 集合失败，状态码=" + response.statusCode());
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(response.body());
        } catch (IOException e) {
            throw new IllegalStateException("创建 ChromaDB 集合失败，响应解析异常", e);
        }
        String id = root.path("id").asText(null);
        if (!StringUtils.hasText(id)) {
            throw new IllegalStateException("创建 ChromaDB 集合失败，响应缺少 id");
        }
        return id;
    }

    private String collectionBase() {
        return stripTrailingSlash(chromaRoot()) + COLLECTIONS_PATH;
    }

    private String chromaRoot() {
        String url = aiConfigService.get().getChromaUrl();
        return StringUtils.hasText(url) ? url.trim() : "http://127.0.0.1:8000";
    }

    private HttpRequest get(String url) {
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .GET()
                .build();
    }

    private HttpRequest post(String url, Map<String, Object> body) {
        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new IllegalStateException("ChromaDB 请求序列化失败", e);
        }
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
    }

    private HttpResponse<String> execute(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ChromaDB 请求被中断", e);
        } catch (IOException e) {
            throw new IllegalStateException("ChromaDB 请求失败：" + e.getMessage(), e);
        }
    }

    private String stripTrailingSlash(String url) {
        return url == null ? "" : url.replaceAll("/+$", "");
    }

    /**
     * 向量检索命中结果。
     */
    @Data
    public static class VectorHit {

        /** 向量 ID */
        private String id;

        /** 余弦距离，相似度 = 1 - distance */
        private double distance;

        /** 关联的知识条目 ID */
        private Long knowledgeId;

        /** 入库文档文本 */
        private String document;
    }
}
