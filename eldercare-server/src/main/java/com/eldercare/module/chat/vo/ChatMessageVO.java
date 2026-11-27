package com.eldercare.module.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会话消息返回项。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long sessionId;

    /** 发送者类型 1用户 2AI 3客服 4系统 */
    private Integer senderType;

    private Long senderId;

    private Integer contentType;

    private String content;

    private String refKnowledgeIds;

    private String refPolicyIds;

    private BigDecimal confidence;

    private Integer readFlag;

    private LocalDateTime createTime;
}
