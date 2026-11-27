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
 * 政策抓取任务表。
 */
@Data
@TableName("crawl_task")
public class CrawlTask implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 任务名称 */
    private String taskName;

    /** 目标站点列表页地址 */
    private String targetUrl;

    /** 列表页 CSS 选择器 */
    private String listSelector;

    /** 详情页 CSS 选择器 */
    private String detailSelector;

    /** 定时表达式（cron） */
    private String cronExpr;

    /** 状态 0停用 1启用 */
    private Integer status;

    /** 最后执行时间 */
    private LocalDateTime lastRunTime;

    /** 最后执行结果说明 */
    private String lastResult;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
