package com.eldercare.module.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 老人端会话列表项。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatSessionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String sessionNo;

    private Integer sessionType;

    private Integer status;

    private Long agentId;

    private String source;

    private String transferReason;

    private String aiSummary;

    private Integer rating;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private LocalDateTime createTime;

    /** 最后一条消息摘要 */
    private String lastMessage;

    private LocalDateTime lastMessageTime;
}
