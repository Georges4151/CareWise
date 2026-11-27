package com.eldercare.module.ai.prompt;

import com.eldercare.module.ai.retriever.RetrievalResult;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.policy.entity.PolicyInfo;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 参考资料格式化器，统一"先知识、后政策"的引用编号规则。
 * <p>供 Prompt 拼装（给模型看的资料块）与回答末尾（给用户看的来源列表）共用同一套编号。</p>
 */
@Component
public class ReferenceFormatter {

    /** 用户侧来源列表里知识标题的最大展示长度 */
    private static final int KNOWLEDGE_TITLE_LIMIT = 18;

    /**
     * 构造给模型看的参考资料块。
     *
     * @param retrieval 检索结果
     * @return 编号连续的资料块，无资料时返回提示语
     */
    public String buildPromptBlock(RetrievalResult retrieval) {
        List<QaKnowledge> knowledgeList = retrieval == null ? null : retrieval.getKnowledgeList();
        List<PolicyInfo> policyList = retrieval == null ? null : retrieval.getPolicyList();
        boolean hasKnowledge = knowledgeList != null && !knowledgeList.isEmpty();
        boolean hasPolicy = policyList != null && !policyList.isEmpty();
        if (!hasKnowledge && !hasPolicy) {
            return "（暂无匹配资料，请如实告知用户并建议转人工）\n";
        }
        List<String> blocks = new ArrayList<>();
        int index = 1;
        if (hasKnowledge) {
            for (QaKnowledge knowledge : knowledgeList) {
                blocks.add("[" + index + "] 知识库：" + safe(knowledge.getQuestion())
                        + "\n答案：" + safe(knowledge.getAnswer()));
                index++;
            }
        }
        if (hasPolicy) {
            for (PolicyInfo policy : policyList) {
                StringBuilder block = new StringBuilder();
                block.append("[").append(index).append("] 政策《").append(safe(policy.getTitle())).append("》");
                if (StringUtils.hasText(policy.getPublishOrg())) {
                    block.append("，发布单位：").append(policy.getPublishOrg());
                }
                String content = StringUtils.hasText(policy.getInterpret())
                        ? policy.getInterpret() : policy.getSummary();
                block.append("\n内容：").append(safe(content));
                blocks.add(block.toString());
                index++;
            }
        }
        return String.join("\n\n", blocks) + "\n";
    }

    /**
     * 构造给用户看的参考来源列表。
     *
     * @param retrieval 检索结果
     * @return 以"参考："开头的来源列表，无资料时返回空字符串
     */
    public String buildFooter(RetrievalResult retrieval) {
        List<QaKnowledge> knowledgeList = retrieval == null ? null : retrieval.getKnowledgeList();
        List<PolicyInfo> policyList = retrieval == null ? null : retrieval.getPolicyList();
        boolean hasKnowledge = knowledgeList != null && !knowledgeList.isEmpty();
        boolean hasPolicy = policyList != null && !policyList.isEmpty();
        if (!hasKnowledge && !hasPolicy) {
            return "";
        }
        List<String> items = new ArrayList<>();
        int index = 1;
        if (hasKnowledge) {
            for (QaKnowledge knowledge : knowledgeList) {
                items.add("[" + index + "] 知识库《" + truncateTitle(safe(knowledge.getQuestion())) + "》");
                index++;
            }
        }
        if (hasPolicy) {
            for (PolicyInfo policy : policyList) {
                items.add("[" + index + "] 政策《" + safe(policy.getTitle()) + "》");
                index++;
            }
        }
        return "参考：" + String.join("；", items);
    }

    private String truncateTitle(String title) {
        return title.length() > KNOWLEDGE_TITLE_LIMIT
                ? title.substring(0, KNOWLEDGE_TITLE_LIMIT) + "…" : title;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
