package com.eldercare.module.system.controller;

import com.eldercare.common.result.Result;
import com.eldercare.module.system.annotation.OpLog;
import com.eldercare.module.system.dto.RoleMenuDTO;
import com.eldercare.module.system.service.SysRoleService;
import com.eldercare.module.system.support.AdminGuard;
import com.eldercare.module.system.vo.MenuTreeVO;
import com.eldercare.module.system.vo.RoleMenuVO;
import com.eldercare.module.user.entity.SysRole;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端角色与菜单权限接口。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class SysRoleController {

    private final SysRoleService sysRoleService;

    /**
     * 角色列表。
     */
    @GetMapping("/roles")
    public Result<List<SysRole>> roles() {
        AdminGuard.check();
        return Result.ok(sysRoleService.roles());
    }

    /**
     * 全部菜单树。
     */
    @GetMapping("/menus")
    public Result<List<MenuTreeVO>> menus() {
        AdminGuard.check();
        return Result.ok(sysRoleService.menuTree());
    }

    /**
     * 查询角色已分配菜单。
     */
    @GetMapping("/roles/{id}/menus")
    public Result<RoleMenuVO> roleMenus(@PathVariable Long id) {
        AdminGuard.check();
        return Result.ok(sysRoleService.roleMenus(id));
    }

    /**
     * 分配角色菜单。
     */
    @PutMapping("/roles/{id}/menus")
    @OpLog(module = "权限管理", action = "分配角色菜单")
    public Result<Void> assignMenus(@PathVariable Long id, @RequestBody RoleMenuDTO dto) {
        AdminGuard.check();
        sysRoleService.assignMenus(id, dto);
        return Result.ok();
    }
}
