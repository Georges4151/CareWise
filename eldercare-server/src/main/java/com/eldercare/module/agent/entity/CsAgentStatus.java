package com.eldercare.module.agent.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 客服坐席状态表。
 */
@Data
@TableName("cs_agent_status")
public class CsAgentStatus implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 客服ID，关联 sys_user.id */
    private Long agentId;

    /** 在线状态 0离线 1在线 2忙碌 */
    private Integer onlineStatus;

    /** 当前接待会话数 */
    private Integer currentCount;

    /** 最大并发会话数 */
    private Integer maxCount;

    /** 最后心跳时间 */
    private LocalDateTime lastHeartbeat;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
