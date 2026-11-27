package com.eldercare.common.util;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 当前登录用户信息，作为 Spring Security 的 principal。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private Long id;

    /** 登录名 */
    private String username;

    /** 角色编码 ELDERLY / AGENT / ADMIN */
    private String roleCode;

    /** 姓名 */
    private String realName;
}
