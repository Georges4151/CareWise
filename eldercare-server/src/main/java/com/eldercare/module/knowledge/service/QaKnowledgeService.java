package com.eldercare.module.knowledge.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.knowledge.dto.KnowledgeAuditDTO;
import com.eldercare.module.knowledge.dto.KnowledgeItemDTO;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.vo.KnowledgeImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 知识条目服务。
 */
public interface QaKnowledgeService {

    /**
     * 知识条目分页。
     */
    PageResult<QaKnowledge> page(long page, long size, Long categoryId, String keyword,
                                 Integer auditStatus, Integer status);

    /**
     * 新增知识条目，默认待审核、启用、人工录入。
     */
    Long create(KnowledgeItemDTO dto);

    /**
     * 修改知识条目。
     */
    void update(Long id, KnowledgeItemDTO dto);

    /**
     * 逻辑删除知识条目。
     */
    void delete(Long id);

    /**
     * 审核知识条目。
     */
    void audit(Long id, KnowledgeAuditDTO dto);

    /**
     * Excel 批量导入知识条目。
     */
    KnowledgeImportResultVO importExcel(MultipartFile file);

    /**
     * 导出知识条目到 Excel。
     */
    void export(Long categoryId, String keyword, HttpServletResponse response);

    /**
     * 重建向量索引（重置向量状态）。
     */
    Map<String, Object> rebuildIndex();
}
