package com.eldercare.module.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.system.dto.UserCreateDTO;
import com.eldercare.module.system.service.SysUserService;
import com.eldercare.module.system.vo.UserVO;
import com.eldercare.module.user.entity.SysUser;
import com.eldercare.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理端账号服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private static final String ROLE_AGENT = "AGENT";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String DEFAULT_PASSWORD = "123456";
    private static final int STATUS_DISABLED = 0;
    private static final int STATUS_NORMAL = 1;

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<UserVO> page(long page, long size, String roleCode, String keyword, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(roleCode)) {
            wrapper.eq(SysUser::getRoleCode, roleCode.trim());
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw)
                    .or().like(SysUser::getRealName, kw)
                    .or().like(SysUser::getPhone, kw));
        }
        wrapper.orderByDesc(SysUser::getCreateTime).orderByDesc(SysUser::getId);

        Page<SysUser> result = sysUserMapper.selectPage(new Page<>(page, size), wrapper);
        List<UserVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public Long create(UserCreateDTO dto) {
        String roleCode = dto.getRoleCode() == null ? "" : dto.getRoleCode().trim().toUpperCase();
        if (!ROLE_AGENT.equals(roleCode) && !ROLE_ADMIN.equals(roleCode)) {
            throw new BizException(ResultCode.PARAM_ERROR, "角色只能是 AGENT 或 ADMIN");
        }
        String username = dto.getUsername().trim();
        Long usernameCount = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (usernameCount != null && usernameCount > 0) {
            throw new BizException(ResultCode.BIZ_ERROR, "账号已存在");
        }

        String phone = StringUtils.hasText(dto.getPhone()) ? dto.getPhone().trim() : null;
        if (phone != null) {
            Long phoneCount = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getPhone, phone));
            if (phoneCount != null && phoneCount > 0) {
                throw new BizException(ResultCode.BIZ_ERROR, "手机号已存在");
            }
        }

        int status = dto.getStatus() == null ? STATUS_NORMAL : dto.getStatus();
        if (status != STATUS_DISABLED && status != STATUS_NORMAL) {
            throw new BizException(ResultCode.PARAM_ERROR, "状态不合法");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(phone);
        user.setRoleCode(roleCode);
        user.setStatus(status);
        try {
            sysUserMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BizException(ResultCode.BIZ_ERROR, "账号已存在");
        }
        return user.getId();
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != STATUS_DISABLED && status != STATUS_NORMAL)) {
            throw new BizException(ResultCode.PARAM_ERROR, "状态不合法");
        }
        if (status == STATUS_DISABLED && id.equals(SecurityUtil.getUserId())) {
            throw new BizException(ResultCode.BIZ_ERROR, "不能停用当前登录账号");
        }
        SysUser exist = sysUserMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "账号不存在");
        }

        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        sysUserMapper.updateById(update);
    }

    @Override
    public Map<String, Object> resetPassword(Long id, String password) {
        SysUser exist = sysUserMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "账号不存在");
        }
        String newPassword = StringUtils.hasText(password) ? password.trim() : DEFAULT_PASSWORD;
        if (newPassword.length() < 6 || newPassword.length() > 32) {
            throw new BizException(ResultCode.PARAM_ERROR, "密码长度需在 6-32 之间");
        }

        SysUser update = new SysUser();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(update);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", id);
        result.put("username", exist.getUsername());
        result.put("password", newPassword);
        return result;
    }

    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setPhone(maskPhone(user.getPhone()));
        vo.setAvatar(user.getAvatar());
        vo.setRoleCode(user.getRoleCode());
        vo.setStatus(user.getStatus());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    /**
     * 手机号脱敏，保留前 3 位与后 4 位。
     */
    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            return phone;
        }
        String value = phone.trim();
        if (value.length() < 8) {
            return value;
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }
}
