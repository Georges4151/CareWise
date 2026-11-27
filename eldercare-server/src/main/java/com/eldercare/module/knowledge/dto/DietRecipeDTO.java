package com.eldercare.module.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 菜谱新增/修改请求。
 */
@Data
public class DietRecipeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜名 */
    @NotBlank(message = "菜名不能为空")
    @Size(max = 100, message = "菜名长度不能超过100")
    private String name;

    /** 餐次 1早餐 2午餐 3晚餐 4加餐 */
    private Integer mealType;

    /** 食材 */
    private String ingredients;

    /** 禁忌人群/食材 */
    private String taboo;

    /** 营养说明 */
    private String nutrition;

    /** 适用标签，逗号分隔 */
    private String suitableTags;

    /** 图片地址 */
    private String imageUrl;

    /** 状态 0下架 1上架 */
    private Integer status;
}
