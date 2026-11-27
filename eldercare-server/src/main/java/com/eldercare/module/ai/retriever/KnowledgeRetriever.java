package com.eldercare.module.ai.retriever;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eldercare.module.ai.config.AiConfigService;
import com.eldercare.module.ai.config.AiSettings;
import com.eldercare.module.ai.vector.ChromaClient;
import com.eldercare.module.ai.vector.OpenAiEmbeddingClient;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.policy.entity.PolicyInfo;
import com.eldercare.module.policy.mapper.PolicyInfoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 知识检索器。
 * <p>保留关键词召回打分作为基础与兜底；向量服务可用时叠加 ChromaDB 语义检索结果，
 * 按 0.7*余弦 + 0.3*关键词分 融合，异常时自动回退纯关键词检索。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgeRetriever {

    private static final int CANDIDATE_LIMIT = 40;
    private static final int POLICY_TOP = 3;
    private static final int MAX_KEYWORDS = 12;
    private static final int MIN_TOP_K = 1;
    private static final int MAX_TOP_K = 20;
    private static final int VECTOR_MIN_CANDIDATES = 10;
    private static final double HIT_THRESHOLD = 0.25D;
    private static final double KEYWORD_WEIGHT = 0.6D;
    private static final double SIMILARITY_WEIGHT = 0.4D;
    private static final double VECTOR_WEIGHT = 0.7D;
    private static final double VECTOR_KEYWORD_WEIGHT = 0.3D;

    private static final Pattern TOKEN_PATTERN = Pattern.compile("[\\u4e00-\\u9fa5]+|[a-zA-Z0-9]+");
    private static final Pattern NOISE_PATTERN =
            Pattern.compile("[\\s\\p{Punct}，。！？、；：\"'（）《》【】…—·]");

    private static final Set<String> STOP_WORDS = Set.of(
            "的", "了", "吗", "呢", "啊", "吧", "我", "你", "他", "她", "它", "们", "是", "有",
            "和", "与", "在", "这", "那", "个", "些", "请问", "一下", "怎么", "如何", "什么",
            "哪些", "可以", "能否", "是否", "需要", "想要", "帮我", "告诉", "问题", "咨询",
            "了解", "时候", "我们", "你们", "这个", "那个", "有没有", "没有", "一个", "有些");

    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final PolicyInfoMapper policyInfoMapper;
    private final AiConfigService aiConfigService;
    private final OpenAiEmbeddingClient embeddingClient;
    private final ChromaClient chromaClient;

    /**
     * 检索知识条目与相关政策。
     *
     * @param question 用户问题
     * @param province 画像省份
     * @param city     画像城市
     */
    public RetrievalResult retrieve(String question, String province, String city) {
        List<String> keywords = extractKeywords(question);
        List<QaKnowledge> candidates = queryCandidates(keywords);

        Map<Long, QaKnowledge> knowledgeMap = new LinkedHashMap<>();
        Map<Long, Double> keywordScores = new LinkedHashMap<>();
        for (QaKnowledge candidate : candidates) {
            knowledgeMap.put(candidate.getId(), candidate);
            keywordScores.put(candidate.getId(), score(question, keywords, candidate));
        }

        Map<Long, Double> finalScores = new LinkedHashMap<>(keywordScores);
        try {
            mergeVectorScores(question, keywords, finalScores, knowledgeMap);
        } catch (Exception e) {
            log.warn("向量检索失败，回退关键词检索：{}", e.getMessage());
            finalScores = keywordScores;
        }

        int topK = resolveTopK();
        List<Map.Entry<Long, Double>> ranked = new ArrayList<>(finalScores.entrySet());
        ranked.sort(Map.Entry.<Long, Double>comparingByValue().reversed());

        List<QaKnowledge> top = new ArrayList<>();
        for (Map.Entry<Long, Double> entry : ranked) {
            if (top.size() >= topK) {
                break;
            }
            QaKnowledge knowledge = knowledgeMap.get(entry.getKey());
            if (knowledge != null) {
                top.add(knowledge);
            }
        }
        double topScore = ranked.isEmpty() ? 0D : Math.min(1D, ranked.get(0).getValue());
        boolean hit = !top.isEmpty() && topScore >= HIT_THRESHOLD;

        List<PolicyInfo> policies = queryPolicies(keywords, province, city);
        return RetrievalResult.builder()
                .knowledgeList(top)
                .policyList(policies)
                .hit(hit)
                .topScore(topScore)
                .build();
    }

    /**
     * 叠加向量检索分数：余弦相似度过滤后与关键词分按 0.7/0.3 融合，同 id 取较大分。
     */
    private void mergeVectorScores(String question, List<String> keywords,
                                   Map<Long, Double> finalScores, Map<Long, QaKnowledge> knowledgeMap) {
        AiSettings settings = aiConfigService.get();
        if (!settings.isVectorEnabled() || !embeddingClient.available() || !chromaClient.heartbeat()) {
            return;
        }
        List<Double> embedding = embeddingClient.embed(question);
        int nResults = Math.max(settings.getTopK() * 2, VECTOR_MIN_CANDIDATES);
        List<ChromaClient.VectorHit> hits = chromaClient.query(embedding, nResults);
        if (hits.isEmpty()) {
            return;
        }
        double threshold = settings.getSimilarityThreshold();
        for (ChromaClient.VectorHit hit : hits) {
            if (hit == null || hit.getKnowledgeId() == null) {
                continue;
            }
            double cosine = 1D - hit.getDistance();
            cosine = Math.max(0D, Math.min(1D, cosine));
            if (cosine < threshold) {
                continue;
            }
            Long knowledgeId = hit.getKnowledgeId();
            QaKnowledge knowledge = qaKnowledgeMapper.selectById(knowledgeId);
            if (knowledge == null
                    || !Integer.valueOf(1).equals(knowledge.getStatus())
                    || !Integer.valueOf(1).equals(knowledge.getAuditStatus())) {
                continue;
            }
            knowledgeMap.put(knowledgeId, knowledge);
            double keywordScore = score(question, keywords, knowledge);
            double fused = VECTOR_WEIGHT * cosine + VECTOR_KEYWORD_WEIGHT * keywordScore;
            finalScores.merge(knowledgeId, fused, Math::max);
        }
    }

    private int resolveTopK() {
        int topK = aiConfigService.get().getTopK();
        return Math.max(MIN_TOP_K, Math.min(MAX_TOP_K, topK));
    }

    /**
     * 根据问题返回相似问法，供相似问题推荐接口复用。
     */
    public List<QaKnowledge> similar(String question, int limit) {
        List<String> keywords = extractKeywords(question);
        List<QaKnowledge> candidates = queryCandidates(keywords);
        List<Scored> scored = new ArrayList<>();
        for (QaKnowledge candidate : candidates) {
            scored.add(new Scored(candidate, score(question, keywords, candidate)));
        }
        scored.sort(Comparator.comparingDouble(Scored::score).reversed());
        List<QaKnowledge> result = new ArrayList<>();
        for (Scored item : scored) {
            if (result.size() >= limit) {
                break;
            }
            result.add(item.knowledge());
        }
        return result;
    }

    private List<QaKnowledge> queryCandidates(List<String> keywords) {
        LambdaQueryWrapper<QaKnowledge> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(QaKnowledge::getStatus, 1)
                .eq(QaKnowledge::getAuditStatus, 1);
        if (keywords.isEmpty()) {
            wrapper.orderByDesc(QaKnowledge::getHitCount);
        } else {
            wrapper.and(nested -> {
                boolean first = true;
                for (String keyword : keywords) {
                    String value = escapeLike(keyword);
                    if (first) {
                        nested.like(QaKnowledge::getQuestion, value);
                        first = false;
                    } else {
                        nested.or().like(QaKnowledge::getQuestion, value);
                    }
                    nested.or().like(QaKnowledge::getSimilarQuestions, value)
                            .or().like(QaKnowledge::getKeywords, value);
                }
            });
            wrapper.orderByDesc(QaKnowledge::getHitCount);
        }
        wrapper.last("limit " + CANDIDATE_LIMIT);
        return qaKnowledgeMapper.selectList(wrapper);
    }

    private List<PolicyInfo> queryPolicies(List<String> keywords, String province, String city) {
        LambdaQueryWrapper<PolicyInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PolicyInfo::getStatus, 2);
        applyRegion(wrapper, province, city);
        if (!keywords.isEmpty()) {
            wrapper.and(nested -> {
                boolean first = true;
                for (String keyword : keywords) {
                    String value = escapeLike(keyword);
                    if (first) {
                        nested.like(PolicyInfo::getTitle, value);
                        first = false;
                    } else {
                        nested.or().like(PolicyInfo::getTitle, value);
                    }
                    nested.or().like(PolicyInfo::getSummary, value)
                            .or().like(PolicyInfo::getInterpret, value)
                            .or().like(PolicyInfo::getContent, value);
                }
            });
        }
        wrapper.orderByDesc(PolicyInfo::getPublishDate);
        wrapper.last("limit " + POLICY_TOP);
        List<PolicyInfo> policies = policyInfoMapper.selectList(wrapper);
        if (policies.isEmpty() && !keywords.isEmpty()) {
            LambdaQueryWrapper<PolicyInfo> fallback = new LambdaQueryWrapper<>();
            fallback.eq(PolicyInfo::getStatus, 2);
            applyRegion(fallback, province, city);
            fallback.orderByDesc(PolicyInfo::getViewCount)
                    .orderByDesc(PolicyInfo::getPublishDate)
                    .last("limit " + POLICY_TOP);
            policies = policyInfoMapper.selectList(fallback);
        }
        return policies;
    }

    private void applyRegion(LambdaQueryWrapper<PolicyInfo> wrapper, String province, String city) {
        if (StringUtils.hasText(province)) {
            wrapper.and(nested -> nested.eq(PolicyInfo::getProvince, province)
                    .or().isNull(PolicyInfo::getProvince)
                    .or().eq(PolicyInfo::getProvince, ""));
        }
    }

    private double score(String question, List<String> keywords, QaKnowledge knowledge) {
        String haystack = safe(knowledge.getQuestion()) + " " + safe(knowledge.getSimilarQuestions())
                + " " + safe(knowledge.getKeywords());
        int matched = 0;
        for (String keyword : keywords) {
            if (haystack.contains(keyword)) {
                matched++;
            }
        }
        double keywordScore = keywords.isEmpty() ? 0D : (double) matched / keywords.size();
        double similarity = Math.max(dice(question, safe(knowledge.getQuestion())),
                maxSimilarQuestionScore(question, knowledge.getSimilarQuestions()));
        double score = KEYWORD_WEIGHT * keywordScore + SIMILARITY_WEIGHT * similarity;
        if (matched > 0 && StringUtils.hasText(knowledge.getKeywords())) {
            score += 0.05D;
        }
        return Math.min(1D, score);
    }

    private double maxSimilarQuestionScore(String question, String similarQuestions) {
        if (!StringUtils.hasText(similarQuestions)) {
            return 0D;
        }
        double max = 0D;
        String[] lines = similarQuestions.split("\\r?\\n");
        for (String line : lines) {
            if (StringUtils.hasText(line)) {
                max = Math.max(max, dice(question, line.trim()));
            }
        }
        return max;
    }

    private double dice(String a, String b) {
        Set<String> left = bigrams(a);
        Set<String> right = bigrams(b);
        if (left.isEmpty() || right.isEmpty()) {
            return 0D;
        }
        int intersection = 0;
        for (String gram : left) {
            if (right.contains(gram)) {
                intersection++;
            }
        }
        return 2.0D * intersection / (left.size() + right.size());
    }

    private Set<String> bigrams(String text) {
        String normalized = NOISE_PATTERN.matcher(safe(text)).replaceAll("");
        Set<String> grams = new HashSet<>();
        for (int i = 0; i + 1 < normalized.length(); i++) {
            grams.add(normalized.substring(i, i + 2));
        }
        return grams;
    }

    /**
     * 中文按 2~4 元切分，英文数字整体保留，去停用词后取较长关键词优先。
     */
    private List<String> extractKeywords(String question) {
        if (!StringUtils.hasText(question)) {
            return List.of();
        }
        Set<String> tokens = new LinkedHashSet<>();
        Matcher matcher = TOKEN_PATTERN.matcher(question);
        while (matcher.find()) {
            String run = matcher.group();
            if (run.matches("[a-zA-Z0-9]+")) {
                if (run.length() >= 2) {
                    tokens.add(run.toLowerCase());
                }
                continue;
            }
            for (int n = 2; n <= 4; n++) {
                for (int i = 0; i + n <= run.length(); i++) {
                    String token = run.substring(i, i + n);
                    if (!STOP_WORDS.contains(token)) {
                        tokens.add(token);
                    }
                }
            }
        }
        return tokens.stream()
                .filter(token -> token.length() >= 2)
                .sorted(Comparator.comparingInt(String::length).reversed())
                .limit(MAX_KEYWORDS)
                .toList();
    }

    private String escapeLike(String value) {
        return value.replace("%", "").replace("_", "");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    /**
     * 候选知识与打分中间结果。
     */
    private record Scored(QaKnowledge knowledge, double score) {
    }
}
