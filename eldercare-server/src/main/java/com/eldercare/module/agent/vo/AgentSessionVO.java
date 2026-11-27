package com.eldercare.module.agent.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 客服工作台会话项。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentSessionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String sessionNo;

    private Long userId;

    /** 脱敏后的登录名 */
    private String username;

    private String realName;

    private Integer status;

    private String transferReason;

    private String aiSummary;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private LocalDateTime createTime;

    /** 最后一条消息摘要 */
    private String lastMessage;

    private LocalDateTime lastMessageTime;

    /** 用户未读消息数 */
    private Long unreadCount;

    private Integer rating;

    /** 排队等待分钟数 */
    private Long waitMinutes;

    /** 排队是否已超 5 分钟 */
    private boolean timeout;
}
