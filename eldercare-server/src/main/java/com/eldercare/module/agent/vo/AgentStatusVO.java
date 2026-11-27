package com.eldercare.module.agent.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 客服在线状态返回。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentStatusVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态文本 online / busy / offline */
    private String status;

    /** 在线状态 0离线 1在线 2忙碌 */
    private Integer onlineStatus;

    private Integer currentCount;

    private Integer maxCount;

    /** 当前在线客服数 */
    private Integer onlineCount;
}
