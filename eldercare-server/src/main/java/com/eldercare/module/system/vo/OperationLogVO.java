package com.eldercare.module.system.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志列表项。
 */
@Data
public class OperationLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    /** 操作人登录名 */
    private String username;

    private String roleCode;

    private String module;

    private String action;

    /** HTTP 方法 + 请求地址 */
    private String requestUri;

    private String ip;

    private Integer costMs;

    private Integer resultCode;

    private LocalDateTime createTime;
}
