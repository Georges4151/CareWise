package com.eldercare.module.knowledge.controller;

import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.module.knowledge.dto.KnowledgeAuditDTO;
import com.eldercare.module.knowledge.dto.KnowledgeItemDTO;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.service.QaKnowledgeService;
import com.eldercare.module.knowledge.vo.KnowledgeImportResultVO;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.support.AdminGuard;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 管理端知识条目接口。
 */
@RestController
@RequestMapping("/api/admin/knowledge")
@RequiredArgsConstructor
public class KnowledgeItemController {

    private final QaKnowledgeService qaKnowledgeService;

    /**
     * 知识条目分页。
     */
    @GetMapping("/items")
    public Result<PageResult<QaKnowledge>> page(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) Long categoryId,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer auditStatus,
                                                @RequestParam(required = false) Integer status) {
        AdminGuard.check();
        return Result.ok(qaKnowledgeService.page(page, size, categoryId, keyword, auditStatus, status));
    }

    /**
     * 新增知识条目。
     */
    @PostMapping("/items")
    @OpLog(module = "知识库", action = "新增知识")
    public Result<Long> create(@RequestBody KnowledgeItemDTO dto) {
        AdminGuard.check();
        return Result.ok(qaKnowledgeService.create(dto));
    }

    /**
     * 修改知识条目。
     */
    @PutMapping("/items/{id}")
    @OpLog(module = "知识库", action = "修改知识")
    public Result<Void> update(@PathVariable Long id, @RequestBody KnowledgeItemDTO dto) {
        AdminGuard.check();
        qaKnowledgeService.update(id, dto);
        return Result.ok();
    }

    /**
     * 删除知识条目。
     */
    @DeleteMapping("/items/{id}")
    @OpLog(module = "知识库", action = "删除知识")
    public Result<Void> delete(@PathVariable Long id) {
        AdminGuard.check();
        qaKnowledgeService.delete(id);
        return Result.ok();
    }

    /**
     * 审核知识条目。
     */
    @PutMapping("/items/{id}/audit")
    @OpLog(module = "知识库", action = "审核知识")
    public Result<Void> audit(@PathVariable Long id, @RequestBody KnowledgeAuditDTO dto) {
        AdminGuard.check();
        qaKnowledgeService.audit(id, dto);
        return Result.ok();
    }

    /**
     * Excel 批量导入。
     */
    @PostMapping("/import")
    @OpLog(module = "知识库", action = "导入知识")
    public Result<KnowledgeImportResultVO> importExcel(@RequestParam("file") MultipartFile file) {
        AdminGuard.check();
        return Result.ok(qaKnowledgeService.importExcel(file));
    }

    /**
     * 条件导出。
     */
    @GetMapping("/export")
    public void export(@RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) String keyword,
                       HttpServletResponse response) {
        AdminGuard.check();
        qaKnowledgeService.export(categoryId, keyword, response);
    }

    /**
     * 重建向量索引。
     */
    @PostMapping("/rebuild-index")
    @OpLog(module = "知识库", action = "重建索引")
    public Result<Map<String, Object>> rebuildIndex() {
        AdminGuard.check();
        return Result.ok(qaKnowledgeService.rebuildIndex());
    }
}
