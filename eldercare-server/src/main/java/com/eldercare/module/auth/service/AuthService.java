package com.eldercare.module.auth.service;

import com.eldercare.module.auth.dto.ChangePasswordDTO;
import com.eldercare.module.auth.dto.LoginDTO;
import com.eldercare.module.auth.dto.RegisterDTO;
import com.eldercare.module.auth.dto.SmsCodeDTO;
import com.eldercare.module.auth.vo.LoginVO;

import java.util.Map;

/**
 * 认证服务。
 */
public interface AuthService {

    /**
     * 老人用户注册，返回新用户ID。
     */
    Long register(RegisterDTO dto);

    /**
     * 账号密码登录。
     */
    LoginVO login(LoginDTO dto);

    /**
     * 发送短信验证码（当前为固定 mock 验证码）。
     */
    Map<String, Object> sendSmsCode(SmsCodeDTO dto);

    /**
     * 退出登录，token 加入黑名单。
     */
    void logout(String token);

    /**
     * 修改密码，修改后强制重新登录。
     */
    void changePassword(ChangePasswordDTO dto);
}
