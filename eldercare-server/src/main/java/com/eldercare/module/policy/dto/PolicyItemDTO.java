package com.eldercare.module.policy.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 后台政策新增与编辑参数（人工录入）。
 */
@Data
public class PolicyItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过 200 个字符")
    private String title;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @Size(max = 50, message = "省份名称过长")
    private String province;

    @Size(max = 50, message = "城市名称过长")
    private String city;

    @Size(max = 100, message = "发布单位过长")
    private String publishOrg;

    private LocalDate publishDate;

    private LocalDate effectiveDate;

    @Size(max = 500, message = "摘要不能超过 500 个字符")
    private String summary;

    private String content;

    private String interpret;

    @Size(max = 500, message = "原文链接过长")
    private String sourceUrl;

    /** 状态 0草稿 1待审核，不传默认草稿 */
    @Min(value = 0, message = "状态取值不正确")
    @Max(value = 1, message = "状态取值不正确")
    private Integer status;
}
