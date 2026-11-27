package com.eldercare.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 提问请求。
 */
@Data
public class ChatAskDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "会话ID不能为空")
    private Long sessionId;

    @NotBlank(message = "问题不能为空")
    @Size(max = 500, message = "问题最多 500 字")
    private String question;
}
