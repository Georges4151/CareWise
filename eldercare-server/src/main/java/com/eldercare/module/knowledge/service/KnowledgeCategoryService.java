package com.eldercare.module.knowledge.service;

import com.eldercare.module.knowledge.dto.KnowledgeCategoryDTO;
import com.eldercare.module.knowledge.vo.KnowledgeCategoryVO;

import java.util.List;

/**
 * 知识分类服务。
 */
public interface KnowledgeCategoryService {

    /**
     * 查询分类树。
     */
    List<KnowledgeCategoryVO> tree();

    /**
     * 新增分类。
     */
    Long create(KnowledgeCategoryDTO dto);

    /**
     * 修改分类。
     */
    void update(Long id, KnowledgeCategoryDTO dto);

    /**
     * 删除分类，存在子分类或知识条目时不允许删除。
     */
    void delete(Long id);
}
