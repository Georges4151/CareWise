package com.eldercare.module.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.knowledge.dto.DietRecipeDTO;
import com.eldercare.module.knowledge.service.DietRecipeService;
import com.eldercare.module.profile.entity.DietRecipe;
import com.eldercare.module.profile.mapper.DietRecipeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 菜谱管理服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DietRecipeServiceImpl implements DietRecipeService {

    private final DietRecipeMapper dietRecipeMapper;

    @Override
    public PageResult<DietRecipe> page(long page, long size, String keyword, String tag) {
        LambdaQueryWrapper<DietRecipe> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(DietRecipe::getName, kw).or().like(DietRecipe::getIngredients, kw));
        }
        if (StringUtils.hasText(tag)) {
            wrapper.like(DietRecipe::getSuitableTags, tag.trim());
        }
        wrapper.orderByDesc(DietRecipe::getCreateTime).orderByDesc(DietRecipe::getId);
        Page<DietRecipe> result = dietRecipeMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result);
    }

    @Override
    public Long create(DietRecipeDTO dto) {
        DietRecipe recipe = new DietRecipe();
        fill(recipe, dto);
        if (recipe.getMealType() == null) {
            recipe.setMealType(1);
        }
        if (recipe.getStatus() == null) {
            recipe.setStatus(1);
        }
        dietRecipeMapper.insert(recipe);
        return recipe.getId();
    }

    @Override
    public void update(Long id, DietRecipeDTO dto) {
        DietRecipe exist = dietRecipeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "菜谱不存在");
        }
        DietRecipe update = new DietRecipe();
        update.setId(id);
        fill(update, dto);
        dietRecipeMapper.updateById(update);
    }

    @Override
    public void delete(Long id) {
        DietRecipe exist = dietRecipeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "菜谱不存在");
        }
        dietRecipeMapper.deleteById(id);
    }

    private void fill(DietRecipe recipe, DietRecipeDTO dto) {
        if (StringUtils.hasText(dto.getName())) {
            recipe.setName(dto.getName().trim());
        }
        recipe.setMealType(dto.getMealType());
        recipe.setIngredients(dto.getIngredients());
        recipe.setTaboo(dto.getTaboo());
        recipe.setNutrition(dto.getNutrition());
        recipe.setSuitableTags(dto.getSuitableTags());
        recipe.setImageUrl(dto.getImageUrl());
        recipe.setStatus(dto.getStatus());
    }
}
