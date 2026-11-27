package com.eldercare.module.system.service;

import com.eldercare.module.system.dto.RoleMenuDTO;
import com.eldercare.module.system.vo.MenuTreeVO;
import com.eldercare.module.system.vo.RoleMenuVO;
import com.eldercare.module.user.entity.SysRole;

import java.util.List;

/**
 * 管理端角色与菜单服务。
 */
public interface SysRoleService {

    /**
     * 角色列表。
     */
    List<SysRole> roles();

    /**
     * 全部菜单树。
     */
    List<MenuTreeVO> menuTree();

    /**
     * 查询角色已分配菜单。
     */
    RoleMenuVO roleMenus(Long roleId);

    /**
     * 分配角色菜单，先删后插。
     */
    void assignMenus(Long roleId, RoleMenuDTO dto);
}
