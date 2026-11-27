package com.eldercare.module.notice.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.notice.dto.NoticeQuery;
import com.eldercare.module.notice.vo.NoticeVO;

/**
 * 我的公告服务。
 */
public interface NoticeService {

    /**
     * 当前用户可见公告分页，带已读标记。
     */
    PageResult<NoticeVO> pageNotices(NoticeQuery query);

    /**
     * 未读公告数。
     */
    long unreadCount();

    /**
     * 标记单条公告已读（幂等）。
     */
    void markRead(Long noticeId);

    /**
     * 全部已发布公告标记已读。
     */
    void markAllRead();
}
