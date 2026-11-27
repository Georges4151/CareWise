package com.eldercare.module.chat.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * AI 回答反馈请求。
 */
@Data
public class FeedbackDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 评价 1有用 -1没用 */
    @NotNull(message = "评价不能为空")
    private Integer rating;

    /** 原因 irrelevant/outdated/confusing/medical/other */
    @Size(max = 32, message = "原因最多 32 字")
    private String reason;

    /** 补充说明 */
    @Size(max = 200, message = "补充说明最多 200 字")
    private String remark;
}
