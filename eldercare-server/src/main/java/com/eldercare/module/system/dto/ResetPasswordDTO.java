package com.eldercare.module.system.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 重置密码请求，密码为空时使用默认密码。
 */
@Data
public class ResetPasswordDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新密码，为空时使用默认密码 */
    private String password;
}
