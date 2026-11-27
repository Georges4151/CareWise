package com.eldercare.module.ai.vector;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eldercare.module.ai.config.AiConfigService;
import com.eldercare.module.ai.config.AiSettings;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识条目向量索引服务，负责单条索引、删除与全量重建。
 * <p>向量服务不可用时静默跳过，不影响关键词检索与问答主流程。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VectorIndexService {

    private static final int STATUS_ENABLED = 1;
    private static final int AUDIT_PASSED = 1;
    private static final int VEC_STATUS_NOT_READY = 0;
    private static final int VEC_STATUS_READY = 1;
    private static final int VEC_STATUS_FAILED = 2;

    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final OpenAiEmbeddingClient embeddingClient;
    private final ChromaClient chromaClient;
    private final AiConfigService aiConfigService;

    /**
     * 索引单条知识，未发布、向量未启用或失败时静默处理，绝不抛出异常。
     */
    public void indexOne(Long knowledgeId) {
        if (knowledgeId == null) {
            return;
        }
        QaKnowledge knowledge = qaKnowledgeMapper.selectById(knowledgeId);
        if (knowledge == null) {
            return;
        }
        if (!isPublished(knowledge)) {
            return;
        }
        indexInternal(knowledge);
    }

    /**
     * 删除单条知识向量，并把向量状态重置为未入库。
     */
    public void removeOne(Long knowledgeId) {
        if (knowledgeId == null) {
            return;
        }
        try {
            chromaClient.delete(String.valueOf(knowledgeId));
        } catch (Exception e) {
            log.warn("删除知识 {} 向量失败：{}", knowledgeId, e.getMessage());
        }
        updateVecStatus(knowledgeId, VEC_STATUS_NOT_READY);
    }

    /**
     * 重建全部已发布知识的向量索引。
     */
    public Map<String, Object> rebuildAll() {
        LambdaQueryWrapper<QaKnowledge> wrapper = new LambdaQueryWrapper<QaKnowledge>()
                .eq(QaKnowledge::getStatus, STATUS_ENABLED)
                .eq(QaKnowledge::getAuditStatus, AUDIT_PASSED);
        Long total = qaKnowledgeMapper.selectCount(wrapper);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total == null ? 0L : total);

        AiSettings settings = aiConfigService.get();
        if (!settings.isVectorEnabled() || !embeddingClient.available()) {
            result.put("success", 0);
            result.put("fail", 0);
            result.put("message", "向量服务不可用，已保留关键词检索");
            return result;
        }

        List<QaKnowledge> list = qaKnowledgeMapper.selectList(wrapper);
        int success = 0;
        int fail = 0;
        for (QaKnowledge knowledge : list) {
            if (indexInternal(knowledge)) {
                success++;
            } else {
                fail++;
            }
        }
        result.put("success", success);
        result.put("fail", fail);
        result.put("message", "向量索引重建完成");
        return result;
    }

    private boolean indexInternal(QaKnowledge knowledge) {
        AiSettings settings = aiConfigService.get();
        if (!settings.isVectorEnabled() || !embeddingClient.available()) {
            return false;
        }
        Long knowledgeId = knowledge.getId();
        try {
            String document = safe(knowledge.getQuestion()) + "\n"
                    + safe(knowledge.getSimilarQuestions()) + "\n"
                    + safe(knowledge.getKeywords());
            List<Double> embedding = embeddingClient.embed(document);
            chromaClient.upsert(String.valueOf(knowledgeId), embedding, document, knowledgeId.intValue());
            updateVecStatus(knowledgeId, VEC_STATUS_READY);
            return true;
        } catch (Exception e) {
            log.warn("知识 {} 向量索引失败：{}", knowledgeId, e.getMessage());
            updateVecStatus(knowledgeId, VEC_STATUS_FAILED);
            return false;
        }
    }

    private boolean isPublished(QaKnowledge knowledge) {
        return Integer.valueOf(STATUS_ENABLED).equals(knowledge.getStatus())
                && Integer.valueOf(AUDIT_PASSED).equals(knowledge.getAuditStatus());
    }

    private void updateVecStatus(Long knowledgeId, int vecStatus) {
        try {
            qaKnowledgeMapper.update(null, new LambdaUpdateWrapper<QaKnowledge>()
                    .set(QaKnowledge::getVecStatus, vecStatus)
                    .eq(QaKnowledge::getId, knowledgeId));
        } catch (Exception e) {
            log.warn("更新知识 {} 向量状态失败：{}", knowledgeId, e.getMessage());
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
