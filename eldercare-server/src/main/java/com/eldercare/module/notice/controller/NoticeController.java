package com.eldercare.module.notice.controller;

import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.module.notice.dto.NoticeQuery;
import com.eldercare.module.notice.service.NoticeService;
import com.eldercare.module.notice.vo.NoticeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 我的公告接口。
 */
@Tag(name = "消息通知")
@RestController
@RequestMapping("/api/notice")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    /**
     * 我的公告分页。
     */
    @Operation(summary = "公告分页")
    @GetMapping("/list")
    public Result<PageResult<NoticeVO>> list(NoticeQuery query) {
        return Result.ok(noticeService.pageNotices(query));
    }

    /**
     * 未读公告数。
     */
    @Operation(summary = "未读数")
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        return Result.ok(noticeService.unreadCount());
    }

    /**
     * 标记单条公告已读。
     */
    @Operation(summary = "标记已读")
    @PutMapping("/{id}/read")
    public Result<Void> read(@PathVariable("id") Long id) {
        noticeService.markRead(id);
        return Result.ok();
    }

    /**
     * 全部已读。
     */
    @Operation(summary = "全部已读")
    @PutMapping("/read-all")
    public Result<Void> readAll() {
        noticeService.markAllRead();
        return Result.ok();
    }
}
