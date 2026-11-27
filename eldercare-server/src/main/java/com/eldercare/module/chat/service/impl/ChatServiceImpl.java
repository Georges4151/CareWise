package com.eldercare.module.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.agent.entity.CsAgentStatus;
import com.eldercare.module.agent.mapper.CsAgentStatusMapper;
import com.eldercare.module.ai.client.StreamAbortedException;
import com.eldercare.module.ai.orchestrator.ChatAnswerListener;
import com.eldercare.module.ai.orchestrator.ChatAnswerResult;
import com.eldercare.module.ai.orchestrator.ChatOrchestrator;
import com.eldercare.module.ai.retriever.KnowledgeRetriever;
import com.eldercare.module.ai.support.QaStatsRecorder;
import com.eldercare.module.chat.dto.ChatAskDTO;
import com.eldercare.module.chat.dto.ChatSessionCreateDTO;
import com.eldercare.module.chat.dto.EvaluationDTO;
import com.eldercare.module.chat.dto.FavoriteQuestionDTO;
import com.eldercare.module.chat.dto.FeedbackDTO;
import com.eldercare.module.chat.dto.TransferDTO;
import com.eldercare.module.chat.entity.AiFeedback;
import com.eldercare.module.chat.entity.ChatFavoriteQuestion;
import com.eldercare.module.chat.entity.ChatMessage;
import com.eldercare.module.chat.entity.ChatSession;
import com.eldercare.module.chat.mapper.AiFeedbackMapper;
import com.eldercare.module.chat.mapper.ChatFavoriteQuestionMapper;
import com.eldercare.module.chat.mapper.ChatMessageMapper;
import com.eldercare.module.chat.mapper.ChatSessionMapper;
import com.eldercare.module.chat.service.ChatService;
import com.eldercare.module.chat.support.ChatPushService;
import com.eldercare.module.chat.vo.ChatMessageVO;
import com.eldercare.module.chat.vo.ChatSessionCreateVO;
import com.eldercare.module.chat.vo.ChatSessionVO;
import com.eldercare.module.chat.vo.HotQuestionVO;
import com.eldercare.module.chat.vo.SimilarQuestionVO;
import com.eldercare.module.chat.vo.TransferVO;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.notice.entity.Notice;
import com.eldercare.module.notice.mapper.NoticeMapper;
import com.eldercare.module.profile.entity.DietRecipe;
import com.eldercare.module.profile.mapper.DietRecipeMapper;
import com.eldercare.module.agent.entity.ServiceEvaluation;
import com.eldercare.module.agent.mapper.ServiceEvaluationMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 老人端智能问答服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private static final long SSE_TIMEOUT_MS = 60_000L;
    private static final String TRANSFER_IDEMPOTENT_KEY = "ec:chat:transfer:%s";
    private static final Duration TRANSFER_IDEMPOTENT_TTL = Duration.ofMinutes(10);
    private static final Duration SIMILAR_CACHE_TTL = Duration.ofMinutes(5);
    private static final DateTimeFormatter SESSION_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final int STATUS_QUEUE = 0;
    private static final int STATUS_AI = 1;
    private static final int STATUS_HUMAN = 2;
    private static final int SESSION_TYPE_AI = 1;
    private static final int SESSION_TYPE_HUMAN = 2;
    private static final int CONTENT_TEXT = 1;
    /** 消息发送者类型：AI（与 chat_message 的 sender_type 约定一致） */
    private static final int SENDER_AI = 2;
    /** 反馈评价：1 有用 */
    private static final int RATING_LIKE = 1;
    /** 反馈评价：-1 没用 */
    private static final int RATING_DISLIKE = -1;
    private static final int NOTICE_TYPE_AGENT_REPLY = 2;
    private static final int DEFAULT_HOT_LIMIT = 8;
    private static final int MAX_HOT_LIMIT = 20;
    private static final int MAX_SUMMARY_LENGTH = 50;

    private static final Set<String> HEALTH_TAGS = Set.of(
            "高血压", "糖尿病", "低盐", "低脂", "低糖", "软食", "清淡", "高钙", "高蛋白", "易消化");

    /** 点踩原因白名单 */
    private static final Set<String> FEEDBACK_REASONS = Set.of(
            "irrelevant", "outdated", "confusing", "medical", "other");

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ChatFavoriteQuestionMapper chatFavoriteQuestionMapper;
    private final AiFeedbackMapper aiFeedbackMapper;
    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final DietRecipeMapper dietRecipeMapper;
    private final CsAgentStatusMapper csAgentStatusMapper;
    private final ServiceEvaluationMapper serviceEvaluationMapper;
    private final NoticeMapper noticeMapper;
    private final KnowledgeRetriever knowledgeRetriever;
    private final ChatOrchestrator chatOrchestrator;
    private final ChatPushService chatPushService;
    private final QaStatsRecorder statsRecorder;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper;

    /** SSE 异步推送线程池，守护线程，容器关闭时统一结束 */
    private final ExecutorService askExecutor = Executors.newFixedThreadPool(8, runnable -> {
        Thread thread = new Thread(runnable, "chat-sse-ask");
        thread.setDaemon(true);
        return thread;
    });

    @PreDestroy
    public void shutdown() {
        askExecutor.shutdownNow();
    }

    @Override
    public ChatSessionCreateVO createOrReuseSession(Long userId, ChatSessionCreateDTO dto) {
        ChatSession session = chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .in(ChatSession::getStatus, STATUS_QUEUE, STATUS_AI, STATUS_HUMAN)
                .orderByDesc(ChatSession::getUpdateTime)
                .last("limit 1"));
        if (session == null) {
            session = new ChatSession();
            session.setSessionNo(generateSessionNo());
            session.setUserId(userId);
            session.setSessionType(SESSION_TYPE_AI);
            session.setStatus(STATUS_AI);
            session.setSource(dto != null && StringUtils.hasText(dto.getSource()) ? dto.getSource() : "首页问答");
            session.setStartTime(LocalDateTime.now());
            chatSessionMapper.insert(session);
        }
        return ChatSessionCreateVO.builder()
                .sessionId(session.getId())
                .sessionNo(session.getSessionNo())
                .status(session.getStatus())
                .build();
    }

    @Override
    public SseEmitter ask(Long userId, ChatAskDTO dto) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emitter.onTimeout(() -> {
            log.warn("SSE 问答超时，userId={}，sessionId={}", userId, dto.getSessionId());
            completeQuietly(emitter);
        });
        emitter.onError(throwable -> log.warn("SSE 连接异常，sessionId={}，原因={}",
                dto.getSessionId(), throwable.getMessage()));

        askExecutor.execute(() -> {
            try {
                ChatAnswerResult result = chatOrchestrator.ask(
                        userId, dto.getSessionId(), dto.getQuestion(), new SseAnswerListener(emitter));
                if (!result.isAborted()) {
                    Map<String, Object> done = new LinkedHashMap<>();
                    done.put("confidence", result.getConfidence());
                    done.put("transferSuggest", result.isTransferSuggest());
                    emitter.send(SseEmitter.event().name("done").data(done, MediaType.APPLICATION_JSON));
                }
                completeQuietly(emitter);
            } catch (StreamAbortedException e) {
                log.info("客户端断开，停止 SSE 推送，sessionId={}", dto.getSessionId());
                completeQuietly(emitter);
            } catch (BizException e) {
                log.warn("SSE 问答业务异常，sessionId={}，原因={}", dto.getSessionId(), e.getMessage());
                sendError(emitter, e.getMessage());
                completeQuietly(emitter);
            } catch (Exception e) {
                log.error("SSE 问答异常，sessionId={}", dto.getSessionId(), e);
                sendError(emitter, ResultCode.AI_UNAVAILABLE.getMessage());
                completeQuietly(emitter);
            }
        });
        return emitter;
    }

    @Override
    public PageResult<ChatSessionVO> listSessions(Long userId, PageQuery query) {
        Page<ChatSession> page = new Page<>(query.getPage(), query.getSize());
        Page<ChatSession> result = chatSessionMapper.selectPage(page, new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getUpdateTime));
        List<ChatSessionVO> records = new ArrayList<>();
        for (ChatSession session : result.getRecords()) {
            records.add(toSessionVO(session));
        }
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public ChatSessionVO getSession(Long userId, Long sessionId) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null || !canViewSession(userId, session)) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        return toSessionVO(session);
    }

    @Override
    public PageResult<ChatMessageVO> listMessages(Long userId, Long sessionId, PageQuery query) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null || !canViewSession(userId, session)) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        Page<ChatMessage> page = new Page<>(query.getPage(), query.getSize());
        Page<ChatMessage> result = chatMessageMapper.selectPage(page, new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByAsc(ChatMessage::getId));
        List<ChatMessageVO> records = new ArrayList<>();
        for (ChatMessage message : result.getRecords()) {
            records.add(toMessageVO(message));
        }
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public TransferVO transfer(Long userId, Long sessionId, TransferDTO dto) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        if (!Integer.valueOf(STATUS_AI).equals(session.getStatus())) {
            throw new BizException(ResultCode.SESSION_STATUS_INVALID, "当前会话状态不允许转人工");
        }
        String requestId = dto.getRequestId();
        if (!StringUtils.hasText(requestId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "requestId 不能为空");
        }
        String idempotentKey = String.format(TRANSFER_IDEMPOTENT_KEY, requestId);
        if (redisUtil.stateHasKey(idempotentKey)) {
            throw new BizException(ResultCode.DUPLICATE_OPERATION);
        }
        redisUtil.stateSet(idempotentKey, "1", TRANSFER_IDEMPOTENT_TTL);

        CsAgentStatus agent = csAgentStatusMapper.selectOne(new LambdaQueryWrapper<CsAgentStatus>()
                .eq(CsAgentStatus::getOnlineStatus, 1)
                .apply("current_count < max_count")
                .orderByAsc(CsAgentStatus::getCurrentCount)
                .last("limit 1"));

        if (agent == null) {
            statsRecorder.transfer();
            saveOfflineNotice(userId, sessionId, dto.getReason());
            return TransferVO.builder()
                    .online(false)
                    .message("当前没有客服在线，已为您留言")
                    .build();
        }

        ChatSession update = new ChatSession();
        update.setId(sessionId);
        update.setStatus(STATUS_QUEUE);
        update.setSessionType(SESSION_TYPE_HUMAN);
        update.setTransferReason(dto.getReason());
        chatSessionMapper.updateById(update);

        long queueSize = redisUtil.stateListRightPush(RedisKeys.chatQueue(), String.valueOf(sessionId));
        statsRecorder.transfer();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sessionId", sessionId);
        payload.put("userId", session.getUserId());
        payload.put("reason", dto.getReason());
        chatPushService.broadcastNewSession(payload);

        return TransferVO.builder()
                .online(true)
                .queuePosition(queueSize < 0 ? 1L : queueSize)
                .estimateWait("约1分钟")
                .agentId(agent.getAgentId())
                .build();
    }

    @Override
    public List<HotQuestionVO> listHotQuestions(int limit) {
        int safeLimit = limit <= 0 ? DEFAULT_HOT_LIMIT : Math.min(limit, MAX_HOT_LIMIT);
        List<HotQuestionVO> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String question : redisUtil.zsetTop(RedisKeys.hotQa("all"), safeLimit)) {
            if (isMeaningfulQuestion(question) && seen.add(question)) {
                result.add(HotQuestionVO.builder().question(question).build());
            }
        }
        if (result.size() < safeLimit) {
            List<QaKnowledge> knowledgeList = qaKnowledgeMapper.selectList(new LambdaQueryWrapper<QaKnowledge>()
                    .eq(QaKnowledge::getStatus, 1)
                    .eq(QaKnowledge::getAuditStatus, 1)
                    .orderByDesc(QaKnowledge::getHitCount)
                    .last("limit " + (safeLimit * 3)));
            for (QaKnowledge knowledge : knowledgeList) {
                if (result.size() >= safeLimit) {
                    break;
                }
                if (isMeaningfulQuestion(knowledge.getQuestion()) && seen.add(knowledge.getQuestion())) {
                    result.add(HotQuestionVO.builder()
                            .id(knowledge.getId())
                            .question(knowledge.getQuestion())
                            .build());
                }
            }
        }
        return result;
    }

    /**
     * 过滤乱码、纯标点等无实际内容的问题，避免出现在热门问题里。
     */
    private boolean isMeaningfulQuestion(String question) {
        if (!StringUtils.hasText(question)) {
            return false;
        }
        return question.codePoints().anyMatch(Character::isLetterOrDigit);
    }

    @Override
    public List<SimilarQuestionVO> listSimilarQuestions(String question) {
        String cacheKey = RedisKeys.simQuestion(question);
        String cached = redisUtil.get(cacheKey);
        if (StringUtils.hasText(cached)) {
            try {
                return objectMapper.readValue(cached, new TypeReference<List<SimilarQuestionVO>>() {
                });
            } catch (Exception e) {
                log.warn("解析相似问题缓存失败，key={}，原因={}", cacheKey, e.getMessage());
            }
        }
        List<QaKnowledge> similarList = knowledgeRetriever.similar(question, 5);
        List<SimilarQuestionVO> result = new ArrayList<>();
        for (QaKnowledge knowledge : similarList) {
            result.add(SimilarQuestionVO.builder()
                    .id(knowledge.getId())
                    .question(knowledge.getQuestion())
                    .build());
        }
        try {
            redisUtil.set(cacheKey, objectMapper.writeValueAsString(result), SIMILAR_CACHE_TTL);
        } catch (Exception e) {
            log.warn("写入相似问题缓存失败，key={}，原因={}", cacheKey, e.getMessage());
        }
        return result;
    }

    @Override
    public PageResult<ChatFavoriteQuestion> listFavorites(Long userId, PageQuery query) {
        Page<ChatFavoriteQuestion> page = new Page<>(query.getPage(), query.getSize());
        Page<ChatFavoriteQuestion> result = chatFavoriteQuestionMapper.selectPage(page,
                new LambdaQueryWrapper<ChatFavoriteQuestion>()
                        .eq(ChatFavoriteQuestion::getUserId, userId)
                        .orderByDesc(ChatFavoriteQuestion::getCreateTime));
        return PageResult.of(result);
    }

    @Override
    public Long addFavorite(Long userId, FavoriteQuestionDTO dto) {
        ChatFavoriteQuestion existing = chatFavoriteQuestionMapper.selectOne(
                new LambdaQueryWrapper<ChatFavoriteQuestion>()
                        .eq(ChatFavoriteQuestion::getUserId, userId)
                        .eq(ChatFavoriteQuestion::getQuestion, dto.getQuestion())
                        .last("limit 1"));
        if (existing != null) {
            return existing.getId();
        }
        ChatFavoriteQuestion favorite = new ChatFavoriteQuestion();
        favorite.setUserId(userId);
        favorite.setQuestion(dto.getQuestion());
        chatFavoriteQuestionMapper.insert(favorite);
        return favorite.getId();
    }

    @Override
    public void removeFavorite(Long userId, Long id) {
        ChatFavoriteQuestion favorite = chatFavoriteQuestionMapper.selectById(id);
        if (favorite == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "收藏记录不存在");
        }
        if (!userId.equals(favorite.getUserId())) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        chatFavoriteQuestionMapper.deleteById(id);
    }

    @Override
    public PageResult<DietRecipe> listRecipes(PageQuery query, String keyword, String tag) {
        LambdaQueryWrapper<DietRecipe> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DietRecipe::getStatus, 1);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(nested -> nested.like(DietRecipe::getName, keyword)
                    .or().like(DietRecipe::getIngredients, keyword));
        }
        if (StringUtils.hasText(tag)) {
            // 过敏/忌口词：排除禁忌食材；健康标签：再按适用标签匹配
            wrapper.notLike(DietRecipe::getTaboo, tag);
            if (HEALTH_TAGS.contains(tag)) {
                wrapper.like(DietRecipe::getSuitableTags, tag);
            }
        }
        wrapper.orderByDesc(DietRecipe::getCreateTime);
        Page<DietRecipe> page = new Page<>(query.getPage(), query.getSize());
        return PageResult.of(dietRecipeMapper.selectPage(page, wrapper));
    }

    @Override
    public void evaluate(Long userId, Long sessionId, EvaluationDTO dto) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        Long evaluated = serviceEvaluationMapper.selectCount(new LambdaQueryWrapper<ServiceEvaluation>()
                .eq(ServiceEvaluation::getSessionId, sessionId));
        if (evaluated != null && evaluated > 0) {
            throw new BizException(ResultCode.DUPLICATE_OPERATION, "该会话已评价过");
        }

        ServiceEvaluation evaluation = new ServiceEvaluation();
        evaluation.setSessionId(sessionId);
        evaluation.setUserId(userId);
        evaluation.setAgentId(session.getAgentId());
        evaluation.setScore(dto.getRating());
        evaluation.setComment(buildComment(dto));
        serviceEvaluationMapper.insert(evaluation);

        ChatSession update = new ChatSession();
        update.setId(sessionId);
        update.setRating(dto.getRating());
        chatSessionMapper.updateById(update);

        statsRecorder.rating(dto.getRating());
    }

    @Override
    public void submitFeedback(Long userId, Long messageId, FeedbackDTO dto) {
        ChatMessage message = chatMessageMapper.selectById(messageId);
        if (message == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "AI 消息不存在");
        }
        if (!Integer.valueOf(SENDER_AI).equals(message.getSenderType())) {
            throw new BizException(ResultCode.PARAM_ERROR, "仅支持对 AI 回答进行反馈");
        }
        ChatSession session = chatSessionMapper.selectById(message.getSessionId());
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(ResultCode.FORBIDDEN);
        }

        Integer rating = dto.getRating();
        if (!Integer.valueOf(RATING_LIKE).equals(rating) && !Integer.valueOf(RATING_DISLIKE).equals(rating)) {
            throw new BizException(ResultCode.PARAM_ERROR, "评价只能是 1 或 -1");
        }
        String reason = StringUtils.hasText(dto.getReason()) ? dto.getReason().trim() : null;
        if (reason != null && !FEEDBACK_REASONS.contains(reason)) {
            throw new BizException(ResultCode.PARAM_ERROR, "反馈原因不合法");
        }
        String remark = StringUtils.hasText(dto.getRemark()) ? dto.getRemark().trim() : null;

        AiFeedback existing = aiFeedbackMapper.selectOne(new LambdaQueryWrapper<AiFeedback>()
                .eq(AiFeedback::getMessageId, messageId)
                .eq(AiFeedback::getUserId, userId)
                .last("limit 1"));
        if (existing == null) {
            AiFeedback feedback = new AiFeedback();
            feedback.setMessageId(messageId);
            feedback.setUserId(userId);
            feedback.setRating(rating);
            feedback.setReason(reason);
            feedback.setRemark(remark);
            aiFeedbackMapper.insert(feedback);
            return;
        }
        // 唯一键保证 (message_id, user_id) 不重复，重复提交时覆盖为最新反馈
        aiFeedbackMapper.update(null, new LambdaUpdateWrapper<AiFeedback>()
                .eq(AiFeedback::getId, existing.getId())
                .set(AiFeedback::getRating, rating)
                .set(AiFeedback::getReason, reason)
                .set(AiFeedback::getRemark, remark));
    }

    /**
     * 会话归属老人本人，或当前登录角色为客服 / 管理员时可查看。
     */
    private boolean canViewSession(Long userId, ChatSession session) {
        if (userId.equals(session.getUserId())) {
            return true;
        }
        String roleCode = SecurityUtil.getRoleCode();
        return "AGENT".equals(roleCode) || "ADMIN".equals(roleCode);
    }

    private ChatSessionVO toSessionVO(ChatSession session) {
        ChatMessage lastMessage = lastMessage(session.getId());
        return ChatSessionVO.builder()
                .id(session.getId())
                .sessionNo(session.getSessionNo())
                .sessionType(session.getSessionType())
                .status(session.getStatus())
                .agentId(session.getAgentId())
                .source(session.getSource())
                .transferReason(session.getTransferReason())
                .aiSummary(session.getAiSummary())
                .rating(session.getRating())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .createTime(session.getCreateTime())
                .lastMessage(lastMessage == null ? null : truncate(lastMessage.getContent(), MAX_SUMMARY_LENGTH))
                .lastMessageTime(lastMessage == null ? null : lastMessage.getCreateTime())
                .build();
    }

    private ChatMessageVO toMessageVO(ChatMessage message) {
        return ChatMessageVO.builder()
                .id(message.getId())
                .sessionId(message.getSessionId())
                .senderType(message.getSenderType())
                .senderId(message.getSenderId())
                .contentType(message.getContentType())
                .content(message.getContent())
                .refKnowledgeIds(message.getRefKnowledgeIds())
                .refPolicyIds(message.getRefPolicyIds())
                .confidence(message.getConfidence())
                .readFlag(message.getReadFlag())
                .createTime(message.getCreateTime())
                .build();
    }

    private ChatMessage lastMessage(Long sessionId) {
        return chatMessageMapper.selectOne(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByDesc(ChatMessage::getId)
                .last("limit 1"));
    }

    private void saveOfflineNotice(Long userId, Long sessionId, String reason) {
        StringBuilder content = new StringBuilder("用户 ")
                .append(userId)
                .append(" 在会话 ")
                .append(sessionId)
                .append(" 中申请人工服务，当前无客服在线。");
        if (StringUtils.hasText(reason)) {
            content.append("留言：").append(reason);
        }
        Notice notice = new Notice();
        notice.setTitle("客服留言已收到");
        notice.setContent(content.toString());
        notice.setNoticeType(NOTICE_TYPE_AGENT_REPLY);
        notice.setTargetRole("ELDERLY");
        notice.setPublishTime(LocalDateTime.now());
        notice.setStatus(1);
        noticeMapper.insert(notice);
    }

    private String buildComment(EvaluationDTO dto) {
        StringBuilder comment = new StringBuilder();
        if (StringUtils.hasText(dto.getContent())) {
            comment.append(dto.getContent().trim());
        }
        if (dto.getTags() != null && !dto.getTags().isEmpty()) {
            if (comment.length() > 0) {
                comment.append("；");
            }
            comment.append("标签：").append(String.join(",", dto.getTags()));
        }
        if (comment.length() == 0) {
            return null;
        }
        return comment.length() > 500 ? comment.substring(0, 500) : comment.toString();
    }

    private String generateSessionNo() {
        return "S" + LocalDateTime.now().format(SESSION_NO_FORMATTER)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String truncate(String text, int maxLength) {
        if (!StringUtils.hasText(text)) {
            return text;
        }
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }

    private void sendError(SseEmitter emitter, String message) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("message", StringUtils.hasText(message) ? message : ResultCode.AI_UNAVAILABLE.getMessage());
            emitter.send(SseEmitter.event().name("error").data(payload, MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            log.warn("发送 SSE error 事件失败：{}", e.getMessage());
        }
    }

    private void completeQuietly(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception e) {
            log.debug("SSE 已关闭，忽略重复 complete：{}", e.getMessage());
        }
    }

    /**
     * SSE 推送回调，客户端断开时抛出中止异常，由编排器保留已生成内容。
     */
    private static final class SseAnswerListener implements ChatAnswerListener {

        private final SseEmitter emitter;

        private SseAnswerListener(SseEmitter emitter) {
            this.emitter = emitter;
        }

        @Override
        public void onMeta(Long messageId, List<Long> knowledgeIds, List<Long> policyIds) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("messageId", messageId);
            payload.put("knowledgeIds", knowledgeIds);
            payload.put("policyIds", policyIds);
            send("meta", payload);
        }

        @Override
        public void onDelta(String text) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("text", text);
            send("delta", payload);
        }

        private void send(String eventName, Object payload) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(payload, MediaType.APPLICATION_JSON));
            } catch (IOException | IllegalStateException e) {
                throw new StreamAbortedException("SSE 推送失败", e);
            }
        }
    }
}
