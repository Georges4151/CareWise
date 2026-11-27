package com.eldercare.module.chat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 回答反馈表，每个用户对同一条 AI 消息只保留一条反馈。
 */
@Data
@TableName("ai_feedback")
public class AiFeedback implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** AI 消息ID，关联 chat_message.id */
    private Long messageId;

    /** 反馈用户ID，关联 sys_user.id */
    private Long userId;

    /** 评价 1有用 -1没用 */
    private Integer rating;

    /** 原因 irrelevant/outdated/confusing/medical/other */
    private String reason;

    /** 补充说明 */
    private String remark;

    /** 创建时间，由数据库默认值维护 */
    private LocalDateTime createdAt;

    /** 更新时间，由数据库自动维护 */
    private LocalDateTime updatedAt;
}
