package com.eldercare.module.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 未命中问题转知识条目请求。
 */
@Data
public class UnknownToKnowledgeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标分类ID */
    private Long categoryId;

    /** 标准问题，为空时取未命中问题原文 */
    private String question;

    /** 标准答案 */
    @NotBlank(message = "标准答案不能为空")
    private String answer;
}
