package com.eldercare.module.system.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.system.vo.OperationLogVO;

import java.time.LocalDate;

/**
 * 操作日志查询服务。
 */
public interface OperationLogService {

    /**
     * 操作日志分页，按时间倒序。
     */
    PageResult<OperationLogVO> page(long page, long size, String username, String module,
                                    LocalDate startDate, LocalDate endDate);
}
