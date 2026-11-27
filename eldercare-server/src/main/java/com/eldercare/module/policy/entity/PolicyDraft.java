package com.eldercare.module.policy.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 政策抓取草稿表。
 */
@Data
@TableName("policy_draft")
public class PolicyDraft implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 抓取任务ID，关联 crawl_task.id */
    private Long taskId;

    /** 抓取到的原始标题 */
    private String rawTitle;

    /** 抓取到的原始正文 */
    private String rawContent;

    /** 原始链接 */
    private String rawUrl;

    /** AI 建议分类名称 */
    private String suggestedCategory;

    /** AI 生成的摘要 */
    private String aiSummary;

    /** 抓取时间 */
    private LocalDateTime fetchTime;

    /** 处理状态 0未处理 1已入库 2已忽略 */
    private Integer handleStatus;

    /** 处理人ID，关联 sys_user.id */
    private Long handleBy;

    /** 入库后生成的政策ID，关联 policy_info.id */
    private Long policyId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
