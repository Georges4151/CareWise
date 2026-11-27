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
 * 政策浏览记录表。
 */
@Data
@TableName("policy_read_log")
public class PolicyReadLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户ID，关联 sys_user.id */
    private Long userId;

    /** 政策ID，关联 policy_info.id */
    private Long policyId;

    /** 累计浏览次数 */
    private Integer readCount;

    /** 最后浏览时间 */
    private LocalDateTime lastReadTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
