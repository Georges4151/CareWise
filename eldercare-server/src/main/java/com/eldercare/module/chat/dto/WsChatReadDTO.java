package com.eldercare.module.chat.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * WebSocket 已读回执。
 */
@Data
public class WsChatReadDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private Long sessionId;
}
