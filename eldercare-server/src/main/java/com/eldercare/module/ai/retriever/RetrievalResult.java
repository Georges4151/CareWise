package com.eldercare.module.ai.retriever;

import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.policy.entity.PolicyInfo;
import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 检索结果：命中的知识片段、可引用的政策、是否命中与最高分。
 */
@Data
@Builder
public class RetrievalResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<QaKnowledge> knowledgeList;

    private List<PolicyInfo> policyList;

    /** 是否达到命中阈值 */
    private boolean hit;

    /** 最高相似分 0~1 */
    private double topScore;

    /**
     * 命中的知识条目ID列表。
     */
    public List<Long> knowledgeIds() {
        List<Long> ids = new ArrayList<>();
        if (knowledgeList != null) {
            for (QaKnowledge knowledge : knowledgeList) {
                ids.add(knowledge.getId());
            }
        }
        return ids;
    }

    /**
     * 引用的政策ID列表。
     */
    public List<Long> policyIds() {
        List<Long> ids = new ArrayList<>();
        if (policyList != null) {
            for (PolicyInfo policy : policyList) {
                ids.add(policy.getId());
            }
        }
        return ids;
    }
}
