package com.eldercare.module.agent.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 客服在线状态切换请求。
 */
@Data
public class AgentStatusDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** online / busy / offline */
    @NotBlank(message = "状态不能为空")
    private String status;
}
