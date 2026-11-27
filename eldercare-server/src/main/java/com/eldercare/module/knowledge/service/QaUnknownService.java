package com.eldercare.module.knowledge.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.knowledge.dto.UnknownToKnowledgeDTO;
import com.eldercare.module.knowledge.entity.QaUnknown;

/**
 * 未命中问题服务。
 */
public interface QaUnknownService {

    /**
     * 未命中问题分页，按提问次数倒序。
     */
    PageResult<QaUnknown> page(long page, long size, String keyword);

    /**
     * 未命中问题转知识条目。
     */
    Long toKnowledge(Long id, UnknownToKnowledgeDTO dto);
}
