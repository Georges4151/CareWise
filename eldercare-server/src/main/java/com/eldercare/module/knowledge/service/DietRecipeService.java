package com.eldercare.module.knowledge.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.knowledge.dto.DietRecipeDTO;
import com.eldercare.module.profile.entity.DietRecipe;

/**
 * 菜谱管理服务。
 */
public interface DietRecipeService {

    /**
     * 菜谱分页。
     */
    PageResult<DietRecipe> page(long page, long size, String keyword, String tag);

    /**
     * 新增菜谱。
     */
    Long create(DietRecipeDTO dto);

    /**
     * 修改菜谱。
     */
    void update(Long id, DietRecipeDTO dto);

    /**
     * 逻辑删除菜谱。
     */
    void delete(Long id);
}
