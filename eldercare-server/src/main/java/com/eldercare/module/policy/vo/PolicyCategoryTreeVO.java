package com.eldercare.module.policy.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 政策分类树节点。
 */
@Data
public class PolicyCategoryTreeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String name;

    private Long parentId;

    private List<PolicyCategoryTreeVO> children = new ArrayList<>();
}
