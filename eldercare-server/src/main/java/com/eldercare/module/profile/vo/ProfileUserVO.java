package com.eldercare.module.profile.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 个人中心中的用户基本信息。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileUserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String username;

    private String realName;

    private String phone;

    private String avatar;

    private String roleCode;
}
