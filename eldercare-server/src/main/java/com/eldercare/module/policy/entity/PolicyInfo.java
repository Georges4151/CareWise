package com.eldercare.module.policy.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 政策信息表。
 */
@Data
@TableName("policy_info")
public class PolicyInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 标题 */
    private String title;

    /** 分类ID，关联 policy_category.id */
    private Long categoryId;

    /** 适用省，空表示全国 */
    private String province;

    /** 适用市，空表示全省/全国 */
    private String city;

    /** 发布单位 */
    private String publishOrg;

    /** 发布日期 */
    private LocalDate publishDate;

    /** 生效日期 */
    private LocalDate effectiveDate;

    /** 摘要 */
    private String summary;

    /** 官方原文 */
    private String content;

    /** 口语化解读（审核后发布） */
    private String interpret;

    /** 原文链接 */
    private String sourceUrl;

    /** 来源类型 1人工录入 2爬虫抓取 */
    private Integer sourceType;

    /** 状态 0草稿 1待审核 2已发布 3已下架 */
    private Integer status;

    /** 浏览量 */
    private Integer viewCount;

    /** 审核人ID，关联 sys_user.id */
    private Long auditBy;

    /** 审核时间 */
    private LocalDateTime auditTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
