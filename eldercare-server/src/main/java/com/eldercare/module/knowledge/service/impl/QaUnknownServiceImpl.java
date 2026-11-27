package com.eldercare.module.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.ai.vector.VectorIndexService;
import com.eldercare.module.knowledge.dto.UnknownToKnowledgeDTO;
import com.eldercare.module.knowledge.entity.KnowledgeCategory;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.entity.QaUnknown;
import com.eldercare.module.knowledge.mapper.KnowledgeCategoryMapper;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.knowledge.mapper.QaUnknownMapper;
import com.eldercare.module.knowledge.service.QaUnknownService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 未命中问题服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QaUnknownServiceImpl implements QaUnknownService {

    private static final int HANDLE_STATUS_CONVERTED = 1;
    private static final int SOURCE_QUESTION_MINING = 3;
    private static final int MAX_KEYWORDS = 5;
    private static final int KEYWORDS_MAX_LENGTH = 255;

    private final QaUnknownMapper qaUnknownMapper;
    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final KnowledgeCategoryMapper knowledgeCategoryMapper;
    private final VectorIndexService vectorIndexService;

    @Override
    public PageResult<QaUnknown> page(long page, long size, String keyword) {
        LambdaQueryWrapper<QaUnknown> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(QaUnknown::getQuestion, keyword.trim());
        }
        wrapper.orderByDesc(QaUnknown::getAskCount).orderByDesc(QaUnknown::getLastAskTime);
        Page<QaUnknown> result = qaUnknownMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long toKnowledge(Long id, UnknownToKnowledgeDTO dto) {
        QaUnknown unknown = qaUnknownMapper.selectById(id);
        if (unknown == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "未命中问题不存在");
        }
        if (unknown.getHandleStatus() != null && unknown.getHandleStatus() == HANDLE_STATUS_CONVERTED) {
            throw new BizException(ResultCode.BIZ_ERROR, "该问题已转知识条目");
        }
        if (dto.getCategoryId() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择知识分类");
        }
        KnowledgeCategory category = knowledgeCategoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "分类不存在");
        }
        if (!StringUtils.hasText(dto.getAnswer())) {
            throw new BizException(ResultCode.PARAM_ERROR, "标准答案不能为空");
        }

        String question = StringUtils.hasText(dto.getQuestion())
                ? dto.getQuestion().trim() : unknown.getQuestion();

        QaKnowledge knowledge = new QaKnowledge();
        knowledge.setCategoryId(dto.getCategoryId());
        knowledge.setQuestion(question);
        knowledge.setAnswer(dto.getAnswer());
        knowledge.setKeywords(buildKeywords(question));
        knowledge.setSourceType(SOURCE_QUESTION_MINING);
        knowledge.setAuditStatus(1);
        knowledge.setStatus(1);
        knowledge.setHitCount(0);
        knowledge.setVecStatus(0);
        qaKnowledgeMapper.insert(knowledge);

        QaUnknown update = new QaUnknown();
        update.setId(id);
        update.setHandleStatus(HANDLE_STATUS_CONVERTED);
        update.setHandleBy(SecurityUtil.getUserId());
        update.setKnowledgeId(knowledge.getId());
        qaUnknownMapper.updateById(update);

        log.info("未命中问题 {} 已转为知识条目 {}", id, knowledge.getId());
        vectorIndexService.indexOne(knowledge.getId());
        return knowledge.getId();
    }

    /**
     * 从问题文本中提取长度不小于 2 的片段作为关键词，最多 5 个。
     */
    private String buildKeywords(String question) {
        if (!StringUtils.hasText(question)) {
            return null;
        }
        String[] parts = question.split("[\\s,，。.？?！!、；;：:（）()\\[\\]【】\"'“”]+");
        Set<String> keywords = new LinkedHashSet<>();
        for (String part : parts) {
            if (part != null && part.length() >= 2) {
                keywords.add(part);
                if (keywords.size() >= MAX_KEYWORDS) {
                    break;
                }
            }
        }
        if (keywords.isEmpty()) {
            return null;
        }
        String joined = String.join(",", keywords);
        return joined.length() <= KEYWORDS_MAX_LENGTH ? joined : joined.substring(0, KEYWORDS_MAX_LENGTH);
    }
}
