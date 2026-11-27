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
 * 服务评价表。
 */
@Data
@TableName("service_evaluation")
public class ServiceEvaluation implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 会话ID，关联 chat_session.id */
    private Long sessionId;

    /** 评价用户ID */
    private Long userId;

    /** 被评价客服ID，AI 会话为空 */
    private Long agentId;

    /** 评分 1-5 */
    private Integer score;

    /** 评价内容 */
    private String comment;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
