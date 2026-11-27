package com.eldercare.module.ai.orchestrator;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 问答编排最终结果。
 */
@Data
@Builder
public class ChatAnswerResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 助手消息ID */
    private Long assistantMessageId;

    /** 最终回答文本（已落库） */
    private String content;

    /** 置信度 0~1 */
    private double confidence;

    /** 是否建议转人工 */
    private boolean transferSuggest;

    /** 是否命中知识库 */
    private boolean hit;

    /** 是否因客户端断开而中止 */
    private boolean aborted;

    /** 引用的知识条目ID */
    private List<Long> knowledgeIds;

    /** 引用的政策ID */
    private List<Long> policyIds;
}
