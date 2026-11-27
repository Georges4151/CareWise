package com.eldercare.module.policy.dto;

import com.eldercare.common.result.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 抓取草稿分页查询参数。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DraftQuery extends PageQuery {

    private static final long serialVersionUID = 1L;

    /** 处理状态 0未处理 1已入库 2已忽略，空表示全部 */
    private Integer status;
}
