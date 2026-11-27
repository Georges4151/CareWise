package com.eldercare.module.knowledge.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 知识分类树节点。
 */
@Data
public class KnowledgeCategoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long parentId;

    private String name;

    private Integer sort;

    private Integer status;

    /** 子分类 */
    private List<KnowledgeCategoryVO> children = new ArrayList<>();
}
