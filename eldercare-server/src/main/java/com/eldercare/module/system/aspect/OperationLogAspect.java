package com.eldercare.module.system.aspect;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.LoginUser;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.entity.OperationLog;
import com.eldercare.module.system.mapper.OperationLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 操作日志切面，记录管理端写操作。
 * <p>切面顺序低于事务优先级，只做旁路记录，任何异常都不影响主流程。</p>
 */
@Slf4j
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10)
@RequiredArgsConstructor
public class OperationLogAspect {

    private static final int MAX_MODULE_LENGTH = 50;
    private static final int MAX_ACTION_LENGTH = 50;
    private static final int MAX_URI_LENGTH = 255;
    private static final int MAX_IP_LENGTH = 50;
    private static final int MAX_ERROR_LENGTH = 500;

    private final OperationLogMapper operationLogMapper;

    @Around("execution(* com.eldercare.module..controller..*.*(..))"
            + " && @annotation(com.eldercare.module.system.annotation.OpLog)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        OpLog opLog = signature.getMethod().getAnnotation(OpLog.class);
        if (opLog == null) {
            return joinPoint.proceed();
        }

        long start = System.currentTimeMillis();
        boolean success = true;
        Integer resultCode = ResultCode.SUCCESS.getCode();
        Throwable error = null;
        try {
            return joinPoint.proceed();
        } catch (Throwable e) {
            success = false;
            error = e;
            resultCode = e instanceof BizException bizException
                    ? bizException.getCode().getCode() : ResultCode.SYSTEM_ERROR.getCode();
            throw e;
        } finally {
            saveLog(opLog, start, success, resultCode, error);
        }
    }

    private void saveLog(OpLog opLog, long start, boolean success, Integer resultCode, Throwable error) {
        try {
            LoginUser loginUser = null;
            try {
                loginUser = SecurityUtil.getLoginUser();
            } catch (Exception ignored) {
                // 未登录或登录态异常时跳过用户信息，日志本身仍可记录
            }

            OperationLog record = new OperationLog();
            if (loginUser != null) {
                record.setUserId(loginUser.getId());
                record.setRoleCode(loginUser.getRoleCode());
            }
            record.setModule(cut(opLog.module(), MAX_MODULE_LENGTH));
            record.setAction(cut(opLog.action(), MAX_ACTION_LENGTH));

            HttpServletRequest request = currentRequest();
            if (request != null) {
                record.setRequestUri(cut(request.getMethod() + " " + request.getRequestURI(), MAX_URI_LENGTH));
                record.setIp(cut(resolveIp(request), MAX_IP_LENGTH));
            }
            record.setCostMs((int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - start));
            record.setResultCode(resultCode);
            operationLogMapper.insert(record);

            if (!success && error != null) {
                log.warn("管理端操作失败：module={}, action={}, error={}",
                        opLog.module(), opLog.action(), cut(error.getMessage(), MAX_ERROR_LENGTH));
            }
        } catch (Exception e) {
            log.warn("操作日志记录失败：{}", e.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }

    private String resolveIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(ip) && !"unknown".equalsIgnoreCase(ip)) {
            int index = ip.indexOf(',');
            return index > 0 ? ip.substring(0, index).trim() : ip.trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(ip) && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }
        return request.getRemoteAddr();
    }

    private String cut(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
