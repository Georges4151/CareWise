package com.eldercare.module.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.notice.dto.NoticeQuery;
import com.eldercare.module.notice.entity.Notice;
import com.eldercare.module.notice.entity.NoticeRead;
import com.eldercare.module.notice.mapper.NoticeMapper;
import com.eldercare.module.notice.mapper.NoticeReadMapper;
import com.eldercare.module.notice.service.NoticeService;
import com.eldercare.module.notice.vo.NoticeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 我的公告服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    /** 公告状态：已发布 */
    private static final int STATUS_PUBLISHED = 1;

    private final NoticeMapper noticeMapper;
    private final NoticeReadMapper noticeReadMapper;

    @Override
    public PageResult<NoticeVO> pageNotices(NoticeQuery query) {
        Long userId = SecurityUtil.getUserId();
        Page<Notice> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<Notice> wrapper = visibleWrapper()
                .eq(query.getType() != null, Notice::getNoticeType, query.getType())
                .orderByDesc(Notice::getPublishTime)
                .orderByDesc(Notice::getId);
        IPage<Notice> result = noticeMapper.selectPage(page, wrapper);

        List<Long> noticeIds = result.getRecords().stream().map(Notice::getId).toList();
        Set<Long> readIds = loadReadIds(userId, noticeIds);
        List<NoticeVO> records = result.getRecords().stream()
                .map(notice -> toVO(notice, readIds.contains(notice.getId())))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public long unreadCount() {
        Long userId = SecurityUtil.getUserId();
        long total = noticeMapper.selectCount(visibleWrapper());
        if (total <= 0) {
            return 0L;
        }
        List<Long> readIds = noticeReadMapper.selectList(new LambdaQueryWrapper<NoticeRead>()
                        .eq(NoticeRead::getUserId, userId))
                .stream()
                .map(NoticeRead::getNoticeId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (readIds.isEmpty()) {
            return total;
        }
        long readVisible = noticeMapper.selectCount(visibleWrapper().in(Notice::getId, readIds));
        return Math.max(0L, total - readVisible);
    }

    @Override
    public void markRead(Long noticeId) {
        Long userId = SecurityUtil.getUserId();
        Notice notice = noticeMapper.selectById(noticeId);
        if (notice == null || !Integer.valueOf(STATUS_PUBLISHED).equals(notice.getStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR, "公告不存在或已下线");
        }
        Long count = noticeReadMapper.selectCount(new LambdaQueryWrapper<NoticeRead>()
                .eq(NoticeRead::getNoticeId, noticeId)
                .eq(NoticeRead::getUserId, userId));
        if (count != null && count > 0) {
            return;
        }
        NoticeRead read = new NoticeRead();
        read.setNoticeId(noticeId);
        read.setUserId(userId);
        read.setReadTime(LocalDateTime.now());
        try {
            noticeReadMapper.insert(read);
        } catch (DuplicateKeyException e) {
            // 并发下唯一键冲突，视为已读
            log.debug("公告已读记录已存在，noticeId={}，userId={}", noticeId, userId);
        }
    }

    @Override
    public void markAllRead() {
        Long userId = SecurityUtil.getUserId();
        List<Notice> notices = noticeMapper.selectList(visibleWrapper().select(Notice::getId));
        if (notices.isEmpty()) {
            return;
        }
        List<Long> noticeIds = notices.stream().map(Notice::getId).toList();
        Set<Long> readIds = loadReadIds(userId, noticeIds);
        LocalDateTime now = LocalDateTime.now();
        for (Long noticeId : noticeIds) {
            if (readIds.contains(noticeId)) {
                continue;
            }
            NoticeRead read = new NoticeRead();
            read.setNoticeId(noticeId);
            read.setUserId(userId);
            read.setReadTime(now);
            try {
                noticeReadMapper.insert(read);
            } catch (DuplicateKeyException e) {
                log.debug("公告已读记录已存在，noticeId={}，userId={}", noticeId, userId);
            }
        }
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    /**
     * 当前用户可见公告：已发布、未过期、目标角色匹配（为空表示全部）。
     */
    private LambdaQueryWrapper<Notice> visibleWrapper() {
        String roleCode = SecurityUtil.getRoleCode();
        return new LambdaQueryWrapper<Notice>()
                .eq(Notice::getStatus, STATUS_PUBLISHED)
                .and(w -> w.isNull(Notice::getTargetRole)
                        .or().eq(Notice::getTargetRole, "")
                        .or().eq(Notice::getTargetRole, roleCode))
                .and(w -> w.isNull(Notice::getExpireTime)
                        .or().gt(Notice::getExpireTime, LocalDateTime.now()));
    }

    private Set<Long> loadReadIds(Long userId, List<Long> noticeIds) {
        if (noticeIds == null || noticeIds.isEmpty()) {
            return Collections.emptySet();
        }
        Set<Long> readIds = new HashSet<>();
        for (NoticeRead read : noticeReadMapper.selectList(new LambdaQueryWrapper<NoticeRead>()
                .eq(NoticeRead::getUserId, userId)
                .in(NoticeRead::getNoticeId, noticeIds))) {
            readIds.add(read.getNoticeId());
        }
        return readIds;
    }

    private NoticeVO toVO(Notice notice, boolean read) {
        NoticeVO vo = new NoticeVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setContent(notice.getContent());
        vo.setNoticeType(notice.getNoticeType());
        vo.setTargetRole(notice.getTargetRole());
        vo.setPublishTime(notice.getPublishTime());
        vo.setExpireTime(notice.getExpireTime());
        vo.setStatus(notice.getStatus());
        vo.setRead(read);
        return vo;
    }
}
