package com.eldercare.module.ai.orchestrator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.module.ai.client.LlmClient;
import com.eldercare.module.ai.client.StreamAbortedException;
import com.eldercare.module.ai.intent.IntentClassifier;
import com.eldercare.module.ai.intent.IntentResult;
import com.eldercare.module.ai.model.ProfileContext;
import com.eldercare.module.ai.post.AnswerPostProcessor;
import com.eldercare.module.ai.prompt.PromptBuilder;
import com.eldercare.module.ai.prompt.ReferenceFormatter;
import com.eldercare.module.ai.retriever.KnowledgeRetriever;
import com.eldercare.module.ai.retriever.RetrievalResult;
import com.eldercare.module.ai.support.QaStatsRecorder;
import com.eldercare.module.chat.entity.ChatMessage;
import com.eldercare.module.chat.entity.ChatSession;
import com.eldercare.module.chat.mapper.ChatMessageMapper;
import com.eldercare.module.chat.mapper.ChatSessionMapper;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.entity.QaUnknown;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.knowledge.mapper.QaUnknownMapper;
import com.eldercare.module.profile.entity.ElderlyProfile;
import com.eldercare.module.profile.entity.ElderlyTag;
import com.eldercare.module.profile.mapper.ElderlyProfileMapper;
import com.eldercare.module.profile.mapper.ElderlyTagMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 智能问答编排器。
 * <p>串起校验、意图识别、画像加载、检索、命中判断、大模型流式（含降级）、后处理与落库统计。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatOrchestrator {

    private static final int SENDER_USER = 1;
    private static final int SENDER_AI = 2;
    private static final int SENDER_AGENT = 3;
    private static final int CONTENT_TEXT = 1;
    private static final int SESSION_STATUS_AI = 1;
    private static final int TAG_DISEASE = 1;
    private static final int TAG_ALLERGY = 2;
    private static final int TAG_TABOO = 3;
    private static final int TAG_NUTRITION = 5;
    private static final int HISTORY_LIMIT = 20;
    /** 对话历史字符预算，约对应 1500 token 的中文上下文预算 */
    private static final int HISTORY_CHAR_BUDGET = 1500;
    private static final int SUMMARY_LENGTH = 60;
    private static final int CHUNK_SIZE = 12;
    private static final double NO_HIT_CONFIDENCE = 0.2D;
    private static final double TRANSFER_THRESHOLD = 0.6D;
    private static final double FALLBACK_MAX_CONFIDENCE = 0.55D;

    private final ChatMessageMapper chatMessageMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final QaUnknownMapper qaUnknownMapper;
    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final ElderlyProfileMapper elderlyProfileMapper;
    private final ElderlyTagMapper elderlyTagMapper;
    private final IntentClassifier intentClassifier;
    private final KnowledgeRetriever knowledgeRetriever;
    private final PromptBuilder promptBuilder;
    private final ReferenceFormatter referenceFormatter;
    private final AnswerPostProcessor postProcessor;
    private final LlmClient llmClient;
    private final QaStatsRecorder statsRecorder;
    private final RedisUtil redisUtil;

    /**
     * 执行一次完整问答。
     *
     * @param userId    老人用户ID
     * @param sessionId 会话ID
     * @param question  用户问题
     * @param listener  流式推送回调
     */
    public ChatAnswerResult ask(Long userId, Long sessionId, String question, ChatAnswerListener listener) {
        String normalizedQuestion = postProcessor.checkInput(question);
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        if (!Integer.valueOf(SESSION_STATUS_AI).equals(session.getStatus())) {
            throw new BizException(ResultCode.SESSION_STATUS_INVALID, "当前会话不是 AI 会话或已结束");
        }

        List<ChatMessage> history = loadHistory(sessionId);

        ChatMessage userMessage = new ChatMessage();
        userMessage.setSessionId(sessionId);
        userMessage.setSenderType(SENDER_USER);
        userMessage.setSenderId(userId);
        userMessage.setContentType(CONTENT_TEXT);
        userMessage.setContent(normalizedQuestion);
        userMessage.setReadFlag(1);
        chatMessageMapper.insert(userMessage);

        ChatMessage assistantMessage = new ChatMessage();
        assistantMessage.setSessionId(sessionId);
        assistantMessage.setSenderType(SENDER_AI);
        assistantMessage.setContentType(CONTENT_TEXT);
        assistantMessage.setContent("");
        assistantMessage.setReadFlag(0);
        chatMessageMapper.insert(assistantMessage);
        Long assistantMessageId = assistantMessage.getId();

        IntentResult intent = intentClassifier.classify(normalizedQuestion);
        ProfileContext profile = loadProfile(userId);
        RetrievalResult retrieval = knowledgeRetriever.retrieve(
                normalizedQuestion, profile.getProvince(), profile.getCity());

        List<Long> knowledgeIds = retrieval.knowledgeIds();
        List<Long> policyIds = retrieval.policyIds();

        boolean aborted = false;
        try {
            listener.onMeta(assistantMessageId, knowledgeIds, policyIds);
        } catch (StreamAbortedException e) {
            log.info("推送 meta 时客户端已断开，sessionId={}", sessionId);
            aborted = true;
        }

        StringBuilder streamed = new StringBuilder();
        String answer = "";
        double confidence = NO_HIT_CONFIDENCE;
        boolean transferSuggest = true;

        if (!aborted) {
            if (!retrieval.isHit()) {
                recordUnknown(sessionId, normalizedQuestion);
                answer = buildNoHitAnswer();
                aborted = emitChunks(answer, listener, streamed);
            } else {
                List<Map<String, String>> messages = promptBuilder.build(
                        normalizedQuestion, profile, intent, retrieval, history);
                try {
                    if (!llmClient.available()) {
                        throw new BizException(ResultCode.AI_UNAVAILABLE);
                    }
                    String modelAnswer = llmClient.streamChat(messages, delta -> {
                        streamed.append(delta);
                        listener.onDelta(delta);
                    });
                    answer = postProcessor.process(modelAnswer, profile.getAllergyWords());
                    answer = stripModelReferenceList(answer);
                    String suffix = answer.length() > streamed.length() && answer.startsWith(streamed.toString())
                            ? answer.substring(streamed.length()) : "";
                    if (StringUtils.hasText(suffix)) {
                        listener.onDelta(suffix);
                        streamed.append(suffix);
                    }
                    String footer = referenceFormatter.buildFooter(retrieval);
                    if (StringUtils.hasText(footer)) {
                        footer = "\n\n" + footer;
                        answer = answer + footer;
                        try {
                            listener.onDelta(footer);
                            streamed.append(footer);
                        } catch (StreamAbortedException ex) {
                            log.info("推送参考来源时客户端已断开，sessionId={}", sessionId);
                            aborted = true;
                        }
                    }
                    confidence = calcConfidence(retrieval);
                    transferSuggest = confidence < TRANSFER_THRESHOLD;
                } catch (StreamAbortedException e) {
                    log.info("流式推送中止，保留已生成内容，sessionId={}", sessionId);
                    aborted = true;
                    answer = streamed.toString();
                    confidence = calcConfidence(retrieval);
                    transferSuggest = confidence < TRANSFER_THRESHOLD;
                } catch (BizException e) {
                    log.warn("大模型调用失败，走降级分支，sessionId={}，原因={}", sessionId, e.getMessage());
                    if (streamed.length() > 0) {
                        String notice = "\n\n（回答生成中断，您可以转人工继续咨询）";
                        try {
                            listener.onDelta(notice);
                            streamed.append(notice);
                        } catch (StreamAbortedException ex) {
                            aborted = true;
                        }
                        answer = streamed.toString();
                    } else {
                        answer = buildFallbackAnswer(retrieval);
                        aborted = emitChunks(answer, listener, streamed);
                    }
                    confidence = Math.min(FALLBACK_MAX_CONFIDENCE, calcConfidence(retrieval));
                    transferSuggest = true;
                }
            }
        }

        finishMessage(assistantMessageId, answer, confidence, knowledgeIds, policyIds);
        if (retrieval.isHit()) {
            incrementHitCount(knowledgeIds);
        }
        updateSessionSummary(session, answer);
        statsRecorder.qa();
        statsRecorder.ai();
        if (retrieval.isHit()) {
            statsRecorder.hit();
        }
        if (StringUtils.hasText(normalizedQuestion)
                && normalizedQuestion.codePoints().anyMatch(Character::isLetterOrDigit)) {
            redisUtil.zsetIncr(RedisKeys.hotQa("all"), normalizedQuestion, 1D);
        }

        return ChatAnswerResult.builder()
                .assistantMessageId(assistantMessageId)
                .content(answer)
                .confidence(confidence)
                .transferSuggest(transferSuggest)
                .hit(retrieval.isHit())
                .aborted(aborted)
                .knowledgeIds(knowledgeIds)
                .policyIds(policyIds)
                .build();
    }

    private List<ChatMessage> loadHistory(Long sessionId) {
        List<ChatMessage> messages = chatMessageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .in(ChatMessage::getSenderType, SENDER_USER, SENDER_AI, SENDER_AGENT)
                .orderByDesc(ChatMessage::getId)
                .last("limit " + HISTORY_LIMIT));
        // 按字符预算从最新往前累积，至少保留最新 1 条
        List<ChatMessage> kept = new ArrayList<>();
        int totalChars = 0;
        for (ChatMessage message : messages) {
            int length = message.getContent() == null ? 0 : message.getContent().length();
            if (!kept.isEmpty() && totalChars + length > HISTORY_CHAR_BUDGET) {
                break;
            }
            kept.add(message);
            totalChars += length;
        }
        Collections.reverse(kept);
        return kept;
    }

    private ProfileContext loadProfile(Long userId) {
        ProfileContext context = new ProfileContext();
        ElderlyProfile profile = elderlyProfileMapper.selectOne(new LambdaQueryWrapper<ElderlyProfile>()
                .eq(ElderlyProfile::getUserId, userId)
                .last("limit 1"));
        if (profile == null) {
            return context;
        }
        context.setProvince(profile.getProvince());
        context.setCity(profile.getCity());
        Integer age = profile.getAge();
        if (age == null && profile.getBirthDate() != null) {
            age = Period.between(profile.getBirthDate(), LocalDate.now()).getYears();
        }
        context.setAge(age);

        List<ElderlyTag> tags = elderlyTagMapper.selectList(new LambdaQueryWrapper<ElderlyTag>()
                .eq(ElderlyTag::getElderlyId, profile.getId()));
        for (ElderlyTag tag : tags) {
            if (!StringUtils.hasText(tag.getTagValue()) || tag.getTagType() == null) {
                continue;
            }
            switch (tag.getTagType()) {
                case TAG_DISEASE -> context.getDiseases().add(tag.getTagValue());
                case TAG_ALLERGY -> context.getAllergies().add(tag.getTagValue());
                case TAG_TABOO -> context.getTaboos().add(tag.getTagValue());
                case TAG_NUTRITION -> context.getNutritionNeeds().add(tag.getTagValue());
                default -> {
                    // 其他标签不进入 Prompt
                }
            }
        }
        return context;
    }

    private String buildNoHitAnswer() {
        StringBuilder answer = new StringBuilder("这个问题我暂时没有查到准确答案，您可以换个说法再问我。");
        List<String> hotQuestions = redisUtil.zsetTop(RedisKeys.hotQa("all"), 3);
        if (!hotQuestions.isEmpty()) {
            answer.append("\n\n大家都在问：");
            for (int i = 0; i < hotQuestions.size(); i++) {
                answer.append("\n").append(i + 1).append(". ").append(hotQuestions.get(i));
            }
        }
        answer.append("\n\n也可以点击下方「转人工」，让客服帮您解答。");
        return answer.toString();
    }

    private String buildFallbackAnswer(RetrievalResult retrieval) {
        if (retrieval.getKnowledgeList() == null || retrieval.getKnowledgeList().isEmpty()) {
            return "我暂时没能完全理解您的问题，建议您换个说法，或者点击「转人工」让客服帮您。";
        }
        StringBuilder answer = new StringBuilder("我先帮您找到这些相关信息：\n");
        for (QaKnowledge knowledge : retrieval.getKnowledgeList()) {
            String content = knowledge.getAnswer() == null ? "" : knowledge.getAnswer();
            if (content.length() > 120) {
                content = content.substring(0, 120) + "……";
            }
            answer.append("· ").append(knowledge.getQuestion()).append("：").append(content).append("\n");
        }
        answer.append("\n我暂时还没完全理解，您可以点击「转人工」让客服帮您。");
        return answer.toString();
    }

    private boolean emitChunks(String text, ChatAnswerListener listener, StringBuilder streamed) {
        for (int i = 0; i < text.length(); i += CHUNK_SIZE) {
            String chunk = text.substring(i, Math.min(text.length(), i + CHUNK_SIZE));
            try {
                listener.onDelta(chunk);
                streamed.append(chunk);
            } catch (StreamAbortedException e) {
                return true;
            }
        }
        return false;
    }

    /**
     * 剥离模型自行输出的参考资料清单（结尾"参考："段落），统一由服务端追加。
     */
    private String stripModelReferenceList(String answer) {
        if (!StringUtils.hasText(answer)) {
            return answer;
        }
        int index = Math.max(answer.lastIndexOf("参考："), answer.lastIndexOf("参考:"));
        // 仅当"参考"出现在结尾 300 字以内且后面确实跟了清单内容时才截断，避免误删正文
        if (index >= 0 && answer.length() - index <= 300
                && (answer.indexOf("《", index) >= 0 || answer.indexOf("；", index) >= 0)) {
            return answer.substring(0, index).trim();
        }
        return answer;
    }

    private double calcConfidence(RetrievalResult retrieval) {
        double value = Math.min(0.95D, 0.6D + retrieval.getTopScore() * 0.35D);
        return Math.round(value * 1000D) / 1000D;
    }

    private void finishMessage(Long messageId, String answer, double confidence,
                               List<Long> knowledgeIds, List<Long> policyIds) {
        ChatMessage update = new ChatMessage();
        update.setId(messageId);
        update.setContent(answer);
        update.setConfidence(BigDecimal.valueOf(confidence).setScale(3, RoundingMode.HALF_UP));
        update.setRefKnowledgeIds(joinIds(knowledgeIds));
        update.setRefPolicyIds(joinIds(policyIds));
        chatMessageMapper.updateById(update);
    }

    private void incrementHitCount(List<Long> knowledgeIds) {
        if (knowledgeIds == null || knowledgeIds.isEmpty()) {
            return;
        }
        for (Long knowledgeId : knowledgeIds) {
            qaKnowledgeMapper.update(null, new UpdateWrapper<QaKnowledge>()
                    .setSql("hit_count = hit_count + 1")
                    .eq("id", knowledgeId));
        }
    }

    private void updateSessionSummary(ChatSession session, String answer) {
        if (!StringUtils.hasText(answer)) {
            return;
        }
        ChatSession update = new ChatSession();
        update.setId(session.getId());
        update.setAiSummary(answer.length() > SUMMARY_LENGTH
                ? answer.substring(0, SUMMARY_LENGTH) : answer);
        chatSessionMapper.updateById(update);
    }

    private void recordUnknown(Long sessionId, String question) {
        QaUnknown existing = qaUnknownMapper.selectOne(new LambdaQueryWrapper<QaUnknown>()
                .eq(QaUnknown::getQuestion, question)
                .last("limit 1"));
        if (existing != null) {
            QaUnknown update = new QaUnknown();
            update.setId(existing.getId());
            update.setSessionId(sessionId);
            update.setAskCount((existing.getAskCount() == null ? 1 : existing.getAskCount()) + 1);
            update.setLastAskTime(LocalDateTime.now());
            qaUnknownMapper.updateById(update);
            return;
        }
        QaUnknown unknown = new QaUnknown();
        unknown.setSessionId(sessionId);
        unknown.setQuestion(question);
        unknown.setAskCount(1);
        unknown.setLastAskTime(LocalDateTime.now());
        unknown.setHandleStatus(0);
        qaUnknownMapper.insert(unknown);
    }

    private String joinIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return null;
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
