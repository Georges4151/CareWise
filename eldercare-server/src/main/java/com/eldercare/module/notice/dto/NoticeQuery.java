package com.eldercare.module.notice.dto;

import com.eldercare.common.result.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 我的公告分页查询参数。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NoticeQuery extends PageQuery {

    private static final long serialVersionUID = 1L;

    /** 公告类型 1政策更新 2客服回复 3系统公告，空表示全部 */
    private Integer type;
}
