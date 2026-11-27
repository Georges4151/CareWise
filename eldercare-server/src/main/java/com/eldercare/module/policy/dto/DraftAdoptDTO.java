package com.eldercare.module.policy.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 抓取草稿采纳参数，均可选。
 */
@Data
public class DraftAdoptDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 分类ID，不传时按建议分类匹配，仍匹配不到则归入默认分类 */
    private Long categoryId;

    /** 口语化解读 */
    private String interpret;
}
