package com.eldercare.module.policy.dto;

import com.eldercare.common.result.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台政策列表查询参数（含全部状态）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PolicyAdminQuery extends PageQuery {

    private static final long serialVersionUID = 1L;

    /** 状态 0草稿 1待审核 2已发布 3已下架，空表示全部 */
    private Integer status;

    private Long categoryId;

    private String keyword;
}
