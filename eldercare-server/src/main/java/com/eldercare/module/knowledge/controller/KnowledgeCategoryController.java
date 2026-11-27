package com.eldercare.module.knowledge.controller;

import com.eldercare.common.result.Result;
import com.eldercare.module.knowledge.dto.KnowledgeCategoryDTO;
import com.eldercare.module.knowledge.service.KnowledgeCategoryService;
import com.eldercare.module.knowledge.vo.KnowledgeCategoryVO;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.support.AdminGuard;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端知识分类接口。
 */
@RestController
@RequestMapping("/api/admin/knowledge/categories")
@RequiredArgsConstructor
public class KnowledgeCategoryController {

    private final KnowledgeCategoryService knowledgeCategoryService;

    /**
     * 分类树。
     */
    @GetMapping
    public Result<List<KnowledgeCategoryVO>> tree() {
        AdminGuard.check();
        return Result.ok(knowledgeCategoryService.tree());
    }

    /**
     * 新增分类。
     */
    @PostMapping
    @OpLog(module = "知识分类", action = "新增分类")
    public Result<Long> create(@RequestBody @Valid KnowledgeCategoryDTO dto) {
        AdminGuard.check();
        return Result.ok(knowledgeCategoryService.create(dto));
    }

    /**
     * 修改分类。
     */
    @PutMapping("/{id}")
    @OpLog(module = "知识分类", action = "修改分类")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid KnowledgeCategoryDTO dto) {
        AdminGuard.check();
        knowledgeCategoryService.update(id, dto);
        return Result.ok();
    }

    /**
     * 删除分类。
     */
    @DeleteMapping("/{id}")
    @OpLog(module = "知识分类", action = "删除分类")
    public Result<Void> delete(@PathVariable Long id) {
        AdminGuard.check();
        knowledgeCategoryService.delete(id);
        return Result.ok();
    }
}
