package com.eldercare.module.agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 快捷话术新增/修改请求。
 */
@Data
public class QuickReplyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "话术标题不能为空")
    @Size(max = 100, message = "话术标题最多 100 字")
    private String title;

    @NotBlank(message = "话术内容不能为空")
    private String content;

    @Size(max = 50, message = "话术分类最多 50 字")
    private String category;

    /** 排序值，越小越靠前 */
    private Integer sort;

    /** 状态 0停用 1正常 */
    private Integer status;
}
