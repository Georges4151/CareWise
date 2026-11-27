package com.eldercare.module.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 知识分类新增/修改请求。
 */
@Data
public class KnowledgeCategoryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 父分类ID，0 或空表示顶级 */
    private Long parentId;

    /** 分类名称 */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称长度不能超过50")
    private String name;

    /** 排序值，越小越靠前 */
    private Integer sort;

    /** 状态 0停用 1正常 */
    private Integer status;
}
