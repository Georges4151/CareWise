package com.eldercare.module.knowledge.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 知识条目新增/修改请求。
 */
@Data
public class KnowledgeItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 分类ID */
    private Long categoryId;

    /** 标准问题 */
    private String question;

    /** 相似问法，换行分隔 */
    private String similarQuestions;

    /** 标准答案 */
    private String answer;

    /** 关键词，逗号分隔 */
    private String keywords;

    /** 关联政策ID */
    private Long refPolicyId;

    /** 状态 0禁用 1启用 */
    private Integer status;
}
