package com.eldercare.module.notice.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.notice.dto.NoticeAdminQuery;
import com.eldercare.module.notice.dto.NoticeDTO;
import com.eldercare.module.notice.entity.Notice;

/**
 * 公告管理（后台）服务。
 */
public interface NoticeAdminService {

    /**
     * 全状态公告分页。
     */
    PageResult<Notice> pageNotices(NoticeAdminQuery query);

    /**
     * 新增公告，返回公告ID。
     */
    Long createNotice(NoticeDTO dto);

    /**
     * 修改公告。
     */
    void updateNotice(Long id, NoticeDTO dto);

    /**
     * 发布公告。
     */
    void publish(Long id);

    /**
     * 删除公告，逻辑下线处理。
     */
    void delete(Long id);
}
