package com.eldercare.module.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.module.system.dto.RoleMenuDTO;
import com.eldercare.module.system.service.SysRoleService;
import com.eldercare.module.system.vo.MenuTreeVO;
import com.eldercare.module.system.vo.RoleMenuVO;
import com.eldercare.module.user.entity.SysMenu;
import com.eldercare.module.user.entity.SysRole;
import com.eldercare.module.user.entity.SysRoleMenu;
import com.eldercare.module.user.mapper.SysMenuMapper;
import com.eldercare.module.user.mapper.SysRoleMapper;
import com.eldercare.module.user.mapper.SysRoleMenuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端角色与菜单服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl implements SysRoleService {

    private static final long ROOT_PARENT_ID = 0L;

    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysRoleMenuMapper sysRoleMenuMapper;

    @Override
    public List<SysRole> roles() {
        return sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .orderByAsc(SysRole::getId));
    }

    @Override
    public List<MenuTreeVO> menuTree() {
        List<SysMenu> menus = sysMenuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));

        Map<Long, MenuTreeVO> voMap = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            voMap.put(menu.getId(), toVO(menu));
        }

        List<MenuTreeVO> roots = new ArrayList<>();
        for (MenuTreeVO vo : voMap.values()) {
            Long parentId = vo.getParentId();
            MenuTreeVO parent = parentId == null ? null : voMap.get(parentId);
            if (parentId == null || parentId == ROOT_PARENT_ID || parent == null) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    @Override
    public RoleMenuVO roleMenus(Long roleId) {
        checkRole(roleId);
        Set<String> menuCodes = sysRoleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream().map(SysRoleMenu::getMenuCode).collect(Collectors.toSet());

        RoleMenuVO result = new RoleMenuVO();
        if (menuCodes.isEmpty()) {
            return result;
        }
        List<SysMenu> menus = sysMenuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        List<Long> menuIds = menus.stream()
                .filter(menu -> menuCodes.contains(menu.getMenuCode()))
                .map(SysMenu::getId)
                .collect(Collectors.toList());
        result.setMenuIds(menuIds);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignMenus(Long roleId, RoleMenuDTO dto) {
        checkRole(roleId);

        Set<String> menuCodes = new LinkedHashSet<>();
        List<Long> menuIds = dto == null ? null : dto.getMenuIds();
        if (menuIds != null && !menuIds.isEmpty()) {
            List<Long> ids = menuIds.stream().filter(id -> id != null).distinct().collect(Collectors.toList());
            if (!ids.isEmpty()) {
                List<SysMenu> menus = sysMenuMapper.selectBatchIds(ids);
                for (SysMenu menu : menus) {
                    if (menu.getMenuCode() != null) {
                        menuCodes.add(menu.getMenuCode());
                    }
                }
            }
        }

        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getRoleId, roleId));

        for (String menuCode : menuCodes) {
            SysRoleMenu roleMenu = new SysRoleMenu();
            roleMenu.setRoleId(roleId);
            roleMenu.setMenuCode(menuCode);
            sysRoleMenuMapper.insert(roleMenu);
        }
        log.info("角色 {} 菜单权限已更新，共 {} 项", roleId, menuCodes.size());
    }

    private void checkRole(Long roleId) {
        if (roleId == null || sysRoleMapper.selectById(roleId) == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "角色不存在");
        }
    }

    private MenuTreeVO toVO(SysMenu menu) {
        MenuTreeVO vo = new MenuTreeVO();
        vo.setId(menu.getId());
        vo.setParentId(menu.getParentId());
        vo.setMenuName(menu.getMenuName());
        vo.setMenuCode(menu.getMenuCode());
        vo.setPath(menu.getPath());
        vo.setIcon(menu.getIcon());
        vo.setSort(menu.getSort());
        vo.setStatus(menu.getStatus());
        return vo;
    }
}
