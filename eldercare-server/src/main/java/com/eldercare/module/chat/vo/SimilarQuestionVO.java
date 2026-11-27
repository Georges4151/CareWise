package com.eldercare.module.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 相似问法项。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimilarQuestionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String question;
}
