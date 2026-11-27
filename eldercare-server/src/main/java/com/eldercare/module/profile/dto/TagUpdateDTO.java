package com.eldercare.module.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 画像标签修改参数。
 */
@Data
public class TagUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 50, message = "标签内容不能超过 50 个字符")
    private String tagValue;

    /** 用户是否确认 0否 1是 */
    @Min(value = 0, message = "确认状态取值不正确")
    @Max(value = 1, message = "确认状态取值不正确")
    private Integer confirmed;
}
