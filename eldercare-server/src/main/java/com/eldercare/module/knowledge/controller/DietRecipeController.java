package com.eldercare.module.knowledge.controller;

import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.module.knowledge.dto.DietRecipeDTO;
import com.eldercare.module.knowledge.service.DietRecipeService;
import com.eldercare.module.profile.entity.DietRecipe;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端菜谱管理接口。
 */
@RestController
@RequestMapping("/api/admin/knowledge/recipes")
@RequiredArgsConstructor
public class DietRecipeController {

    private final DietRecipeService dietRecipeService;

    /**
     * 菜谱分页。
     */
    @GetMapping
    public Result<PageResult<DietRecipe>> page(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String tag) {
        AdminGuard.check();
        return Result.ok(dietRecipeService.page(page, size, keyword, tag));
    }

    /**
     * 新增菜谱。
     */
    @PostMapping
    @OpLog(module = "菜谱管理", action = "新增菜谱")
    public Result<Long> create(@RequestBody @Valid DietRecipeDTO dto) {
        AdminGuard.check();
        return Result.ok(dietRecipeService.create(dto));
    }

    /**
     * 修改菜谱。
     */
    @PutMapping("/{id}")
    @OpLog(module = "菜谱管理", action = "修改菜谱")
    public Result<Void> update(@PathVariable Long id, @RequestBody @Valid DietRecipeDTO dto) {
        AdminGuard.check();
        dietRecipeService.update(id, dto);
        return Result.ok();
    }

    /**
     * 删除菜谱。
     */
    @DeleteMapping("/{id}")
    @OpLog(module = "菜谱管理", action = "删除菜谱")
    public Result<Void> delete(@PathVariable Long id) {
        AdminGuard.check();
        dietRecipeService.delete(id);
        return Result.ok();
    }
}
