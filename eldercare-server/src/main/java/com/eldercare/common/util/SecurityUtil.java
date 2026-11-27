package com.eldercare.common.util;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 登录用户上下文工具。
 */
public final class SecurityUtil {

    private static final String ROLE_ADMIN = "ADMIN";

    private SecurityUtil() {
    }

    public static LoginUser getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    public static Long getUserId() {
        return getLoginUser().getId();
    }

    public static String getRoleCode() {
        return getLoginUser().getRoleCode();
    }

    public static boolean isAdmin() {
        return ROLE_ADMIN.equals(getLoginUser().getRoleCode());
    }
}
