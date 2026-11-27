package com.eldercare.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 老人端以 HTTP 方式发送人工会话消息（WebSocket 不可用时的兜底通道）。
 */
@Data
public class ChatSendDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 消息内容 */
    @NotBlank(message = "消息内容不能为空")
    @Size(max = 2000, message = "消息内容最多 2000 字")
    private String content;

    /** 内容类型 1文本 2图片 3菜谱卡片 4政策卡片 */
    private Integer type;
}
