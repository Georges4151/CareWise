package com.eldercare.module.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 转人工结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否有客服在线 */
    private boolean online;

    /** 排队位置，无客服时为空 */
    private Long queuePosition;

    /** 预计等待时长 */
    private String estimateWait;

    /** 接待客服ID */
    private Long agentId;

    /** 无客服时的提示文案 */
    private String message;
}
