package com.eldercare.module.system.support;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.SecurityUtil;

/**
 * 管理端权限校验工具。
 */
public final class AdminGuard {

    private AdminGuard() {
    }

    /**
     * 校验当前登录用户是否为管理员，不是则抛出无权限异常。
     */
    public static void check() {
        if (!SecurityUtil.isAdmin()) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
    }
}
