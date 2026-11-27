package com.eldercare.module.system.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 角色已分配菜单。
 */
@Data
public class RoleMenuVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<Long> menuIds = new ArrayList<>();
}
