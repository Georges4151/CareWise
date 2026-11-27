package com.eldercare.module.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.system.entity.OperationLog;
import com.eldercare.module.system.mapper.OperationLogMapper;
import com.eldercare.module.system.service.OperationLogService;
import com.eldercare.module.system.vo.OperationLogVO;
import com.eldercare.module.user.entity.SysUser;
import com.eldercare.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 操作日志查询服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper operationLogMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    public PageResult<OperationLogVO> page(long page, long size, String username, String module,
                                           LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BizException(ResultCode.PARAM_ERROR, "开始日期不能晚于结束日期");
        }

        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            List<SysUser> users = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                    .like(SysUser::getUsername, username.trim()));
            if (users.isEmpty()) {
                return PageResult.of(Collections.emptyList(), 0, page, size);
            }
            wrapper.in(OperationLog::getUserId,
                    users.stream().map(SysUser::getId).collect(Collectors.toList()));
        }
        if (StringUtils.hasText(module)) {
            wrapper.like(OperationLog::getModule, module.trim());
        }
        if (startDate != null) {
            wrapper.ge(OperationLog::getCreateTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.le(OperationLog::getCreateTime, endDate.atTime(LocalTime.MAX));
        }
        wrapper.orderByDesc(OperationLog::getCreateTime).orderByDesc(OperationLog::getId);

        Page<OperationLog> result = operationLogMapper.selectPage(new Page<>(page, size), wrapper);
        Map<Long, String> usernames = loadUsernames(result.getRecords());
        List<OperationLogVO> records = result.getRecords().stream()
                .map(log -> toVO(log, usernames.get(log.getUserId())))
                .collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private Map<Long, String> loadUsernames(List<OperationLog> logs) {
        Set<Long> userIds = logs.stream()
                .map(OperationLog::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        user -> StringUtils.hasText(user.getUsername()) ? user.getUsername() : user.getRealName(),
                        (a, b) -> a));
    }

    private OperationLogVO toVO(OperationLog log, String username) {
        OperationLogVO vo = new OperationLogVO();
        vo.setId(log.getId());
        vo.setUserId(log.getUserId());
        vo.setUsername(username);
        vo.setRoleCode(log.getRoleCode());
        vo.setModule(log.getModule());
        vo.setAction(log.getAction());
        vo.setRequestUri(log.getRequestUri());
        vo.setIp(log.getIp());
        vo.setCostMs(log.getCostMs());
        vo.setResultCode(log.getResultCode());
        vo.setCreateTime(log.getCreateTime());
        return vo;
    }
}
