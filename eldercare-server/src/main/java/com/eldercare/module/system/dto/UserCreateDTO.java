package com.eldercare.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理端新增客服/管理员账号请求。
 */
@Data
public class UserCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录名 */
    @NotBlank(message = "账号不能为空")
    @Size(min = 4, max = 50, message = "账号长度需在 4-50 之间")
    private String username;

    /** 初始密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度需在 6-32 之间")
    private String password;

    /** 姓名 */
    @Size(max = 50, message = "姓名长度不能超过50")
    private String realName;

    /** 手机号 */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** 角色编码 AGENT / ADMIN */
    @NotBlank(message = "角色不能为空")
    private String roleCode;

    /** 状态 0停用 1正常 */
    private Integer status;
}
