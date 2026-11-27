package com.eldercare.module.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 画像标签新增参数。
 */
@Data
public class TagCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 标签类型 1慢病 2过敏 3忌口 4口味偏好 5营养需求 6其他 */
    @NotNull(message = "标签类型不能为空")
    @Min(value = 1, message = "标签类型取值不正确")
    @Max(value = 6, message = "标签类型取值不正确")
    private Integer tagType;

    @NotBlank(message = "标签内容不能为空")
    @Size(max = 50, message = "标签内容不能超过 50 个字符")
    private String tagValue;
}
