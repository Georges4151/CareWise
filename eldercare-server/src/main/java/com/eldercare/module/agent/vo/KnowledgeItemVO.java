package com.eldercare.module.agent.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 客服知识检索结果项。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String question;

    private String answer;
}
