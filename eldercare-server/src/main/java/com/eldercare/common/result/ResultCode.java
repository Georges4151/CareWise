package com.eldercare.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一业务返回码。
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(0, "ok"),

    PARAM_ERROR(10001, "参数不合法"),
    PARAM_VALIDATE_FAILED(10002, "参数校验失败"),

    UNAUTHORIZED(20001, "未登录或登录已过期"),
    TOKEN_INVALID(20002, "登录凭证已失效"),
    FORBIDDEN(20003, "没有操作权限"),
    LOGIN_FAILED(20004, "账号或密码错误"),
    ACCOUNT_DISABLED(20005, "账号已被停用"),
    LOGIN_LOCKED(20006, "登录失败次数过多，请10分钟后再试"),

    BIZ_ERROR(30000, "业务处理失败"),
    PHONE_REGISTERED(30101, "手机号已注册"),
    OLD_PASSWORD_ERROR(30102, "原密码不正确"),
    SESSION_NOT_FOUND(30103, "会话不存在"),
    SESSION_STATUS_INVALID(30104, "当前会话状态不允许该操作"),
    DUPLICATE_OPERATION(30105, "请勿重复操作"),

    POLICY_STATUS_INVALID(30201, "政策当前状态不允许该操作"),
    KNOWLEDGE_DUPLICATE(30301, "知识条目已存在"),

    AI_UNAVAILABLE(40001, "智能服务暂时不可用，请稍后再试"),
    AI_NOT_HIT(40002, "知识库里暂时没有答案"),
    AI_TIMEOUT(40003, "智能回答超时"),
    RATE_LIMIT(40004, "问得有点快，歇一会儿再问"),

    SYSTEM_ERROR(50001, "系统开小差了，请稍后再试");

    private final int code;
    private final String message;
}
