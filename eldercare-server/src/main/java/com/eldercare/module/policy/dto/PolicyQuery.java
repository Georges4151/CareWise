package com.eldercare.module.policy.dto;

import com.eldercare.common.result.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 政策列表查询参数。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PolicyQuery extends PageQuery {

    private static final long serialVersionUID = 1L;

    /** 分类ID */
    private Long categoryId;

    /** 关键词，匹配标题与摘要 */
    private String keyword;

    /** 适用省份 */
    private String province;

    /** 发布日期起（yyyy-MM-dd） */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /** 发布日期止（yyyy-MM-dd） */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;
}
