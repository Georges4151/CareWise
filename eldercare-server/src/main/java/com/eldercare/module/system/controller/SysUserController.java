package com.eldercare.module.system.controller;

import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.dto.ResetPasswordDTO;
import com.eldercare.module.system.dto.UserCreateDTO;
import com.eldercare.module.system.dto.UserStatusDTO;
import com.eldercare.module.system.service.SysUserService;
import com.eldercare.module.system.support.AdminGuard;
import com.eldercare.module.system.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端账号管理接口。
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class SysUserController {

    private final SysUserService sysUserService;

    /**
     * 用户/客服分页。
     */
    @GetMapping
    public Result<PageResult<UserVO>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String roleCode,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status) {
        AdminGuard.check();
        return Result.ok(sysUserService.page(page, size, roleCode, keyword, status));
    }

    /**
     * 新增客服/管理员账号。
     */
    @PostMapping
    @OpLog(module = "账号管理", action = "新增账号")
    public Result<Long> create(@RequestBody @Valid UserCreateDTO dto) {
        AdminGuard.check();
        return Result.ok(sysUserService.create(dto));
    }

    /**
     * 启用/停用账号。
     */
    @PutMapping("/{id}/status")
    @OpLog(module = "账号管理", action = "修改账号状态")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody @Valid UserStatusDTO dto) {
        AdminGuard.check();
        sysUserService.updateStatus(id, dto.getStatus());
        return Result.ok();
    }

    /**
     * 重置密码。
     */
    @PutMapping("/{id}/reset-password")
    @OpLog(module = "账号管理", action = "重置密码")
    public Result<Map<String, Object>> resetPassword(@PathVariable Long id,
                                                     @RequestBody(required = false) ResetPasswordDTO dto) {
        AdminGuard.check();
        return Result.ok(sysUserService.resetPassword(id, dto == null ? null : dto.getPassword()));
    }
}
