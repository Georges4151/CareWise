package com.eldercare.module.chat.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会话消息表。
 */
@Data
@TableName("chat_message")
public class ChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 会话ID，关联 chat_session.id */
    private Long sessionId;

    /** 发送者类型 1用户 2AI 3客服 4系统 */
    private Integer senderType;

    /** 发送者ID */
    private Long senderId;

    /** 内容类型 1文本 2图片 3菜谱卡片 4政策卡片 */
    private Integer contentType;

    /** 内容或图片地址 */
    private String content;

    /** 引用的知识条目ID，逗号分隔 */
    private String refKnowledgeIds;

    /** 引用的政策ID，逗号分隔 */
    private String refPolicyIds;

    /** AI 置信度（0.000-1.000） */
    private BigDecimal confidence;

    /** 对方是否已读 0未读 1已读 */
    private Integer readFlag;

    /** 发送时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
