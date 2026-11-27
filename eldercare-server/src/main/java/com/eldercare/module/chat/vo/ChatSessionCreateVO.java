package com.eldercare.module.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 会话创建/复用结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatSessionCreateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long sessionId;

    private String sessionNo;

    private Integer status;
}
