package com.eldercare.module.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.notice.dto.NoticeAdminQuery;
import com.eldercare.module.notice.dto.NoticeDTO;
import com.eldercare.module.notice.entity.Notice;
import com.eldercare.module.notice.mapper.NoticeMapper;
import com.eldercare.module.notice.service.NoticeAdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 公告管理（后台）服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeAdminServiceImpl implements NoticeAdminService {

    /** 公告状态：0草稿 1已发布 2已下线 */
    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int STATUS_OFFLINE = 2;
    private static final int DEFAULT_NOTICE_TYPE = 3;

    private final NoticeMapper noticeMapper;

    @Override
    public PageResult<Notice> pageNotices(NoticeAdminQuery query) {
        Page<Notice> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .eq(query.getType() != null, Notice::getNoticeType, query.getType())
                .eq(query.getStatus() != null, Notice::getStatus, query.getStatus())
                .orderByDesc(Notice::getCreateTime)
                .orderByDesc(Notice::getId);
        IPage<Notice> result = noticeMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    @Override
    public Long createNotice(NoticeDTO dto) {
        Notice notice = new Notice();
        notice.setTitle(dto.getTitle().trim());
        notice.setContent(dto.getContent());
        notice.setNoticeType(dto.getNoticeType() == null ? DEFAULT_NOTICE_TYPE : dto.getNoticeType());
        notice.setTargetRole(dto.getTargetRole());
        notice.setExpireTime(dto.getExpireTime());
        int status = dto.getStatus() == null ? STATUS_PUBLISHED : dto.getStatus();
        notice.setStatus(status);
        if (status == STATUS_PUBLISHED) {
            notice.setPublishTime(LocalDateTime.now());
        }
        noticeMapper.insert(notice);
        return notice.getId();
    }

    @Override
    public void updateNotice(Long id, NoticeDTO dto) {
        Notice exist = noticeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "公告不存在");
        }
        Notice update = new Notice();
        update.setId(id);
        update.setTitle(dto.getTitle().trim());
        update.setContent(dto.getContent());
        update.setNoticeType(dto.getNoticeType());
        update.setTargetRole(dto.getTargetRole());
        update.setExpireTime(dto.getExpireTime());
        if (dto.getStatus() != null) {
            update.setStatus(dto.getStatus());
            if (dto.getStatus() == STATUS_PUBLISHED && exist.getPublishTime() == null) {
                update.setPublishTime(LocalDateTime.now());
            }
        }
        noticeMapper.updateById(update);
    }

    @Override
    public void publish(Long id) {
        Notice exist = noticeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "公告不存在");
        }
        Notice update = new Notice();
        update.setId(id);
        update.setStatus(STATUS_PUBLISHED);
        update.setPublishTime(LocalDateTime.now());
        noticeMapper.updateById(update);
    }

    /**
     * 公告无逻辑删除字段，删除时置为已下线状态。
     */
    @Override
    public void delete(Long id) {
        Notice exist = noticeMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "公告不存在");
        }
        Notice update = new Notice();
        update.setId(id);
        update.setStatus(STATUS_OFFLINE);
        noticeMapper.updateById(update);
    }
}
