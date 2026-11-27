package com.eldercare.module.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 账号启用/停用请求。
 */
@Data
public class UserStatusDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态 0停用 1正常 */
    @NotNull(message = "状态不能为空")
    private Integer status;
}
