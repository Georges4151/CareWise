package com.eldercare.module.auth.controller;

import com.eldercare.common.result.Result;
import com.eldercare.module.auth.dto.ChangePasswordDTO;
import com.eldercare.module.auth.dto.LoginDTO;
import com.eldercare.module.auth.dto.RegisterDTO;
import com.eldercare.module.auth.dto.SmsCodeDTO;
import com.eldercare.module.auth.service.AuthService;
import com.eldercare.module.auth.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 认证接口。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String HEADER_AUTHORIZATION = "Authorization";
    private static final String TOKEN_PREFIX = "Bearer ";

    private final AuthService authService;

    /**
     * 注册。
     */
    @PostMapping("/register")
    public Result<Long> register(@RequestBody @Valid RegisterDTO dto) {
        return Result.ok(authService.register(dto));
    }

    /**
     * 登录。
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO dto) {
        return Result.ok(authService.login(dto));
    }

    /**
     * 获取短信验证码。
     */
    @PostMapping("/sms-code")
    public Result<Map<String, Object>> smsCode(@RequestBody @Valid SmsCodeDTO dto) {
        return Result.ok(authService.sendSmsCode(dto));
    }

    /**
     * 退出登录。
     */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        authService.logout(resolveToken(request));
        return Result.ok();
    }

    /**
     * 修改密码。
     */
    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody @Valid ChangePasswordDTO dto) {
        authService.changePassword(dto);
        return Result.ok();
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(HEADER_AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith(TOKEN_PREFIX)) {
            return header.substring(TOKEN_PREFIX.length()).trim();
        }
        return null;
    }
}
