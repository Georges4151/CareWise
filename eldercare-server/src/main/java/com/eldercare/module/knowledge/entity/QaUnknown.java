package com.eldercare.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 未命中问题表。
 */
@Data
@TableName("qa_unknown")
public class QaUnknown implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 会话ID，关联 chat_session.id */
    private Long sessionId;

    /** 未命中的用户问题 */
    private String question;

    /** 被提问次数 */
    private Integer askCount;

    /** 最后提问时间 */
    private LocalDateTime lastAskTime;

    /** 处理状态 0待处理 1已转知识 2已忽略 */
    private Integer handleStatus;

    /** 处理人ID，关联 sys_user.id */
    private Long handleBy;

    /** 转成的知识条目ID，关联 qa_knowledge.id */
    private Long knowledgeId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
