package com.eldercare.module.policy.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 政策审核参数。
 */
@Data
public class PolicyAuditDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** true 通过，false 驳回 */
    @NotNull(message = "请选择审核结果")
    private Boolean pass;

    /** 驳回原因 */
    @Size(max = 500, message = "驳回原因不能超过 500 个字符")
    private String reason;
}
