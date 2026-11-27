package com.eldercare.module.system.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 管理端账号列表项，手机号已脱敏。
 */
@Data
public class UserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String username;

    private String realName;

    /** 脱敏后的手机号 */
    private String phone;

    private String avatar;

    private String roleCode;

    private Integer status;

    private LocalDateTime lastLoginTime;

    private LocalDateTime createTime;
}
