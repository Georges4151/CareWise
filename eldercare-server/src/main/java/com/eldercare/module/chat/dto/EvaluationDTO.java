package com.eldercare.module.chat.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 服务评价请求。
 */
@Data
public class EvaluationDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分最小为 1")
    @Max(value = 5, message = "评分最大为 5")
    private Integer rating;

    @Size(max = 300, message = "评价内容最多 300 字")
    private String content;

    /** 评价标签 */
    private List<String> tags;
}
