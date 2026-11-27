package com.eldercare.module.profile.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 菜谱表。
 */
@Data
@TableName("diet_recipe")
public class DietRecipe implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 菜名 */
    private String name;

    /** 餐次 1早餐 2午餐 3晚餐 4加餐 */
    private Integer mealType;

    /** 食材 */
    private String ingredients;

    /** 禁忌人群/食材 */
    private String taboo;

    /** 营养说明 */
    private String nutrition;

    /** 适用标签，逗号分隔，如 高血压,低盐 */
    private String suitableTags;

    /** 图片地址 */
    private String imageUrl;

    /** 状态 0下架 1上架 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
