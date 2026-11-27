package com.eldercare.module.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 操作日志表。
 */
@Data
@TableName("operation_log")
public class OperationLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 操作人ID */
    private Long userId;

    /** 操作人角色编码 */
    private String roleCode;

    /** 业务模块 */
    private String module;

    /** 操作动作 */
    private String action;

    /** 请求地址 */
    private String requestUri;

    /** 客户端 IP */
    private String ip;

    /** 耗时（毫秒） */
    private Integer costMs;

    /** 结果码，0 表示成功 */
    private Integer resultCode;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
