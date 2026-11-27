package com.eldercare.module.ai.prompt;

import com.eldercare.module.ai.intent.IntentClassifier;
import com.eldercare.module.ai.intent.IntentResult;
import com.eldercare.module.ai.model.ProfileContext;
import com.eldercare.module.ai.retriever.RetrievalResult;
import com.eldercare.module.chat.entity.ChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Prompt 构造器，按开发文档 7.2 的骨架拼装系统提示与用户问题。
 * <p>画像只放年龄、地区、慢病、过敏、忌口，不传手机号、地址等隐私字段。</p>
 */
@Component
@RequiredArgsConstructor
public class PromptBuilder {

    private static final String ROLE_SYSTEM = "system";
    private static final String ROLE_USER = "user";
    private static final String EMPTY_TEXT = "无";

    private final ReferenceFormatter referenceFormatter;

    /**
     * 构造大模型消息列表。
     *
     * @param question  当前问题
     * @param profile   用户画像
     * @param intent    意图
     * @param retrieval 检索结果
     * @param history   最近若干条历史消息（时间正序）
     */
    public List<Map<String, String>> build(String question, ProfileContext profile, IntentResult intent,
                                           RetrievalResult retrieval, List<ChatMessage> history) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是社区居家养老服务中心的咨询员，说话简短、口语化，先说结论再解释，不超过 250 字。\n\n");

        prompt.append("【用户画像】\n");
        prompt.append("年龄：").append(profile.getAge() == null ? "未知" : profile.getAge() + "岁");
        prompt.append("；地区：").append(textOrDefault(profile.getRegion()));
        prompt.append("；慢病：").append(joinOrNone(profile.getDiseases()));
        prompt.append("；过敏：").append(joinOrNone(profile.getAllergies()));
        prompt.append("；忌口：").append(joinOrNone(profile.getTaboos()));
        prompt.append("\n\n");

        prompt.append("【约束】\n")
                .append("1. 只依据【参考资料】回答，资料没写的不要编，直接说\"这块我还不确定，帮您转人工\"。\n")
                .append("2. 涉及具体金额、申请条件、办理时限，必须注明来自哪份政策。\n")
                .append("3. 建议的饮食里不能出现用户过敏或忌口的食材。\n")
                .append("4. 只有回答确实涉及用药剂量、服药方法、疾病诊断或治疗方案时，才在最后单独一行写\"具体请以医生意见为准\"；"
                        + "政策、饮食、生活服务、闲聊类回答一律不要出现这句话。\n")
                .append("5. 引用参考资料时，在相应句子后面用 [编号] 标注，例如 [1]；"
                        + "不要输出“知识#”“政策#”这类内部编号，也不要编造资料里没有的编号。"
                        + "不要在回答结尾自行列出参考资料清单，系统会自动附上。\n\n");

        appendIntentHint(prompt, intent);

        prompt.append("【参考资料】\n");
        prompt.append(referenceFormatter.buildPromptBlock(retrieval));
        prompt.append("\n");

        prompt.append("【对话历史】\n");
        appendHistory(prompt, history);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message(ROLE_SYSTEM, prompt.toString()));
        messages.add(message(ROLE_USER, question));
        return messages;
    }

    private void appendIntentHint(StringBuilder prompt, IntentResult intent) {
        if (intent == null || !StringUtils.hasText(intent.getIntent())) {
            return;
        }
        switch (intent.getIntent()) {
            case IntentClassifier.POLICY -> prompt.append("【本轮重点】用户咨询政策，请给出适用条件、办理方式和政策名称，不确定的提醒转人工。引用资料时在句末标注 [编号]\n\n");
            case IntentClassifier.DIET -> prompt.append("【本轮重点】用户咨询饮食，请给出具体、易操作的做法，严格避开过敏与忌口食材。\n\n");
            case IntentClassifier.SERVICE -> prompt.append("【本轮重点】用户咨询生活服务，请说明服务内容、预约方式和注意事项。\n\n");
            default -> {
                // 闲聊不附加额外约束
            }
        }
    }

    private void appendHistory(StringBuilder prompt, List<ChatMessage> history) {
        if (history == null || history.isEmpty()) {
            prompt.append("（无）\n");
            return;
        }
        for (ChatMessage message : history) {
            String label = switch (message.getSenderType() == null ? 0 : message.getSenderType()) {
                case 1 -> "用户";
                case 2 -> "AI";
                case 3 -> "客服";
                default -> "系统";
            };
            prompt.append(label).append("：").append(safe(message.getContent())).append("\n");
        }
    }

    private Map<String, String> message(String role, String content) {
        Map<String, String> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    private String joinOrNone(List<String> values) {
        return values == null || values.isEmpty() ? EMPTY_TEXT : String.join("、", values);
    }

    private String textOrDefault(String value) {
        return StringUtils.hasText(value) ? value : "未知";
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
