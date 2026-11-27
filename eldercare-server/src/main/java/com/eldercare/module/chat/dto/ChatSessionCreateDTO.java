package com.eldercare.module.chat.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建或复用会话请求。
 */
@Data
public class ChatSessionCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 入口来源，如 首页问答 / 政策页 / 人工入口 */
    private String source;
}
