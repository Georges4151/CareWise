package com.eldercare.module.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.JwtUtil;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.auth.dto.ChangePasswordDTO;
import com.eldercare.module.auth.dto.LoginDTO;
import com.eldercare.module.auth.dto.RegisterDTO;
import com.eldercare.module.auth.dto.SmsCodeDTO;
import com.eldercare.module.auth.service.AuthService;
import com.eldercare.module.auth.vo.LoginVO;
import com.eldercare.module.auth.vo.UserInfoVO;
import com.eldercare.module.profile.entity.ElderlyProfile;
import com.eldercare.module.profile.mapper.ElderlyProfileMapper;
import com.eldercare.module.user.entity.SysUser;
import com.eldercare.module.user.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 认证服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String ROLE_ELDERLY = "ELDERLY";
    private static final int STATUS_NORMAL = 1;
    private static final int STATUS_DISABLED = 0;
    private static final int MAX_FAIL_COUNT = 5;
    private static final Duration FAIL_WINDOW = Duration.ofMinutes(10);
    private static final String MOCK_SMS_CODE = "123456";
    private static final Duration SMS_CODE_TTL = Duration.ofMinutes(5);
    private static final Duration SMS_CD = Duration.ofSeconds(60);
    private static final String TOKEN_TYPE = "Bearer";

    private final SysUserMapper sysUserMapper;
    private final ElderlyProfileMapper elderlyProfileMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RedisUtil redisUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterDTO dto) {
        Long usernameCount = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername()));
        if (usernameCount != null && usernameCount > 0) {
            throw new BizException(ResultCode.PHONE_REGISTERED, "该账号已注册");
        }

        String phone = StringUtils.hasText(dto.getPhone()) ? dto.getPhone() : dto.getUsername();
        Long phoneCount = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getPhone, phone));
        if (phoneCount != null && phoneCount > 0) {
            throw new BizException(ResultCode.PHONE_REGISTERED);
        }

        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(phone);
        user.setRoleCode(ROLE_ELDERLY);
        user.setStatus(STATUS_NORMAL);
        sysUserMapper.insert(user);

        ElderlyProfile profile = new ElderlyProfile();
        profile.setUserId(user.getId());
        profile.setGender(0);
        elderlyProfileMapper.insert(profile);

        return user.getId();
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        String failKey = RedisKeys.authFail(dto.getUsername());
        if (parseCount(redisUtil.stateGet(failKey)) >= MAX_FAIL_COUNT) {
            throw new BizException(ResultCode.LOGIN_LOCKED);
        }

        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername())
                .last("limit 1"));

        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            long failCount = redisUtil.incrWithExpire(failKey, FAIL_WINDOW);
            if (failCount >= MAX_FAIL_COUNT) {
                throw new BizException(ResultCode.LOGIN_LOCKED);
            }
            throw new BizException(ResultCode.LOGIN_FAILED);
        }

        if (user.getStatus() != null && user.getStatus() == STATUS_DISABLED) {
            throw new BizException(ResultCode.ACCOUNT_DISABLED);
        }

        redisUtil.stateDelete(failKey);

        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginTime(LocalDateTime.now());
        sysUserMapper.updateById(update);

        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRoleCode());
        redisUtil.stateSet(RedisKeys.authToken(user.getId()), token, Duration.ofSeconds(jwtUtil.getExpireSeconds()));

        UserInfoVO userInfo = new UserInfoVO(user.getId(), user.getUsername(), user.getRealName(),
                user.getRoleCode(), user.getAvatar());
        return LoginVO.builder()
                .token(token)
                .tokenType(TOKEN_TYPE)
                .expiresIn(jwtUtil.getExpireSeconds())
                .user(userInfo)
                .build();
    }

    @Override
    public Map<String, Object> sendSmsCode(SmsCodeDTO dto) {
        String phone = dto.getPhone();
        if (redisUtil.stateHasKey(RedisKeys.authSmsCd(phone))) {
            throw new BizException(ResultCode.RATE_LIMIT, "验证码发送过于频繁，请稍后再试");
        }
        redisUtil.stateSet(RedisKeys.authSms(phone), MOCK_SMS_CODE, SMS_CODE_TTL);
        redisUtil.stateSet(RedisKeys.authSmsCd(phone), "1", SMS_CD);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", MOCK_SMS_CODE);
        result.put("expireSeconds", SMS_CODE_TTL.getSeconds());
        return result;
    }

    @Override
    public void logout(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        try {
            Claims claims = jwtUtil.parse(token);
            String jti = jwtUtil.getJti(claims);
            Long userId = jwtUtil.getUserId(claims);
            Date expiration = claims.getExpiration();
            long remainingSeconds = expiration == null ? 0 : (expiration.getTime() - System.currentTimeMillis()) / 1000;
            if (jti != null && remainingSeconds > 0) {
                redisUtil.stateSet(RedisKeys.authBlack(jti), "1", Duration.ofSeconds(remainingSeconds));
            }
            redisUtil.stateDelete(RedisKeys.authToken(userId));
        } catch (BizException e) {
            log.warn("退出登录时 token 解析失败：{}", e.getMessage());
        }
    }

    @Override
    public void changePassword(ChangePasswordDTO dto) {
        Long userId = SecurityUtil.getUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BizException(ResultCode.OLD_PASSWORD_ERROR);
        }

        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        sysUserMapper.updateById(update);

        // 强制重新登录
        redisUtil.stateDelete(RedisKeys.authToken(userId));
    }

    private long parseCount(String value) {
        if (!StringUtils.hasText(value)) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
