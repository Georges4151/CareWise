package com.eldercare.module.policy.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 政策抓取任务新增与修改参数。
 */
@Data
public class CrawlTaskDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "任务名称不能为空")
    @Size(max = 100, message = "任务名称不能超过 100 个字符")
    private String taskName;

    @NotBlank(message = "目标地址不能为空")
    @Size(max = 500, message = "目标地址不能超过 500 个字符")
    private String targetUrl;

    @Size(max = 255, message = "列表选择器过长")
    private String listSelector;

    @Size(max = 255, message = "详情选择器过长")
    private String detailSelector;

    @Size(max = 50, message = "cron 表达式过长")
    private String cronExpr;

    /** 状态 0停用 1启用 */
    @Min(value = 0, message = "状态取值不正确")
    @Max(value = 1, message = "状态取值不正确")
    private Integer status;
}
