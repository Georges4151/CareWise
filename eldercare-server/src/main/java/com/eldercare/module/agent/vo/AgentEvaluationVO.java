package com.eldercare.module.agent.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 客服评价列表项。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentEvaluationVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long sessionId;

    private String sessionNo;

    private Long userId;

    private String userName;

    private Integer score;

    private String comment;

    private LocalDateTime createTime;
}
