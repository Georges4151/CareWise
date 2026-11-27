package com.eldercare.module.notice.controller;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.notice.dto.NoticeAdminQuery;
import com.eldercare.module.notice.dto.NoticeDTO;
import com.eldercare.module.notice.entity.Notice;
import com.eldercare.module.notice.service.NoticeAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公告管理（后台）接口，仅管理员可访问。
 */
@Tag(name = "公告管理")
@RestController
@RequestMapping("/api/admin/notices")
@RequiredArgsConstructor
public class AdminNoticeController {

    private final NoticeAdminService noticeAdminService;

    /**
     * 全状态公告分页。
     */
    @Operation(summary = "公告分页（含草稿）")
    @GetMapping
    public Result<PageResult<Notice>> list(NoticeAdminQuery query) {
        requireAdmin();
        return Result.ok(noticeAdminService.pageNotices(query));
    }

    /**
     * 新增公告。
     */
    @Operation(summary = "新增公告")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid NoticeDTO dto) {
        requireAdmin();
        return Result.ok(noticeAdminService.createNotice(dto));
    }

    /**
     * 修改公告。
     */
    @Operation(summary = "修改公告")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id,
                               @RequestBody @Valid NoticeDTO dto) {
        requireAdmin();
        noticeAdminService.updateNotice(id, dto);
        return Result.ok();
    }

    /**
     * 发布公告。
     */
    @Operation(summary = "发布公告")
    @PutMapping("/{id}/publish")
    public Result<Void> publish(@PathVariable("id") Long id) {
        requireAdmin();
        noticeAdminService.publish(id);
        return Result.ok();
    }

    /**
     * 删除公告。
     */
    @Operation(summary = "删除公告")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        requireAdmin();
        noticeAdminService.delete(id);
        return Result.ok();
    }

    /**
     * 校验当前用户是否为管理员。
     */
    private void requireAdmin() {
        if (!SecurityUtil.isAdmin()) {
            throw new BizException(ResultCode.FORBIDDEN, "没有操作权限");
        }
    }
}
