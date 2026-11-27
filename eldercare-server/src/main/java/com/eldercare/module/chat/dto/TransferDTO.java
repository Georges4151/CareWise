package com.eldercare.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 转人工请求。
 */
@Data
public class TransferDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 255, message = "转人工原因最多 255 字")
    private String reason;

    /** 幂等请求ID，10 分钟内重复提交会被拒绝 */
    @NotBlank(message = "requestId 不能为空")
    private String requestId;
}
