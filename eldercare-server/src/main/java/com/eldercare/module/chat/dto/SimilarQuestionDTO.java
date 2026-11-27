package com.eldercare.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 相似问法查询请求。
 */
@Data
public class SimilarQuestionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "问题不能为空")
    @Size(max = 500, message = "问题最多 500 字")
    private String question;
}
