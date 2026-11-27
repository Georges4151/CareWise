package com.eldercare.module.system.service;

import com.eldercare.common.result.PageResult;
import com.eldercare.module.system.dto.UserCreateDTO;
import com.eldercare.module.system.vo.UserVO;

import java.util.Map;

/**
 * 管理端账号服务。
 */
public interface SysUserService {

    /**
     * 用户/客服分页。
     */
    PageResult<UserVO> page(long page, long size, String roleCode, String keyword, Integer status);

    /**
     * 新增客服/管理员账号。
     */
    Long create(UserCreateDTO dto);

    /**
     * 启用/停用账号。
     */
    void updateStatus(Long id, Integer status);

    /**
     * 重置密码，返回明文新密码（演示用）。
     */
    Map<String, Object> resetPassword(Long id, String password);
}
