package com.eldercare.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 系统参数批量修改项。
 */
@Data
public class ConfigItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 配置键 */
    @NotBlank(message = "配置键不能为空")
    private String configKey;

    /** 配置值 */
    private String configValue;
}
