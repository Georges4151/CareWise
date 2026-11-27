package com.eldercare.module.system.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 角色菜单分配请求。
 */
@Data
public class RoleMenuDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜单ID列表 */
    private List<Long> menuIds;
}
