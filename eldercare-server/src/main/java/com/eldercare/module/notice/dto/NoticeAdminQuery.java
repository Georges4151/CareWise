package com.eldercare.module.notice.dto;

import com.eldercare.common.result.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台公告分页查询参数。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NoticeAdminQuery extends PageQuery {

    private static final long serialVersionUID = 1L;

    /** 公告类型 1政策更新 2客服回复 3系统公告 */
    private Integer type;

    /** 状态 0草稿 1已发布 2已下线 */
    private Integer status;
}
