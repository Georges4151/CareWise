package com.eldercare.module.system.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 菜单树节点。
 */
@Data
public class MenuTreeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long parentId;

    private String menuName;

    private String menuCode;

    private String path;

    private String icon;

    private Integer sort;

    private Integer status;

    private List<MenuTreeVO> children = new ArrayList<>();
}
