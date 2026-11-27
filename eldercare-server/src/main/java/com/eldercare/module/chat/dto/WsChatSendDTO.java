package com.eldercare.module.chat.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * WebSocket 发送消息。
 */
@Data
public class WsChatSendDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private Long sessionId;

    /** 消息内容 */
    private String content;

    /** 内容类型 1文本 2图片 3菜谱卡片 4政策卡片 */
    private Integer type;
}
