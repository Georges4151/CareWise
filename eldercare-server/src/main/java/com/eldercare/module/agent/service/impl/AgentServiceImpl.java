package com.eldercare.module.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.module.agent.dto.AgentStatusDTO;
import com.eldercare.module.agent.dto.QuickReplyDTO;
import com.eldercare.module.agent.entity.CsAgentStatus;
import com.eldercare.module.agent.entity.QuickReply;
import com.eldercare.module.agent.entity.ServiceEvaluation;
import com.eldercare.module.agent.mapper.CsAgentStatusMapper;
import com.eldercare.module.agent.mapper.QuickReplyMapper;
import com.eldercare.module.agent.mapper.ServiceEvaluationMapper;
import com.eldercare.module.agent.service.AgentService;
import com.eldercare.module.agent.vo.AgentEvaluationVO;
import com.eldercare.module.agent.vo.AgentSessionVO;
import com.eldercare.module.agent.vo.AgentStatusVO;
import com.eldercare.module.agent.vo.AgentUserProfileVO;
import com.eldercare.module.agent.vo.KnowledgeItemVO;
import com.eldercare.module.ai.support.QaStatsRecorder;
import com.eldercare.module.chat.entity.ChatMessage;
import com.eldercare.module.chat.entity.ChatSession;
import com.eldercare.module.chat.mapper.ChatMessageMapper;
import com.eldercare.module.chat.mapper.ChatSessionMapper;
import com.eldercare.module.chat.support.ChatPushService;
import com.eldercare.module.knowledge.entity.QaKnowledge;
import com.eldercare.module.knowledge.mapper.QaKnowledgeMapper;
import com.eldercare.module.profile.entity.ElderlyProfile;
import com.eldercare.module.profile.entity.ElderlyTag;
import com.eldercare.module.profile.entity.HealthRecord;
import com.eldercare.module.profile.entity.MedicationRecord;
import com.eldercare.module.profile.mapper.ElderlyProfileMapper;
import com.eldercare.module.profile.mapper.ElderlyTagMapper;
import com.eldercare.module.profile.mapper.HealthRecordMapper;
import com.eldercare.module.profile.mapper.MedicationRecordMapper;
import com.eldercare.module.user.entity.SysUser;
import com.eldercare.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 客服坐席服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private static final int STATUS_OFFLINE = 0;
    private static final int STATUS_QUEUE = 0;
    private static final int STATUS_ONLINE = 1;
    private static final int STATUS_BUSY = 2;
    private static final int SESSION_STATUS_QUEUE = 0;
    private static final int SESSION_STATUS_HUMAN = 2;
    private static final int SESSION_STATUS_FINISHED = 3;
    private static final int SESSION_STATUS_TIMEOUT = 4;
    private static final int SESSION_TYPE_HUMAN = 2;
    private static final int SENDER_USER = 1;
    private static final int SENDER_SYSTEM = 4;
    private static final int DEFAULT_MAX_COUNT = 5;
    private static final int WAIT_TIMEOUT_MINUTES = 5;
    private static final int MAX_MESSAGE_LENGTH = 50;
    private static final String ACCEPT_LOCK_SCENE = "accept";

    private final CsAgentStatusMapper csAgentStatusMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final SysUserMapper sysUserMapper;
    private final ElderlyProfileMapper elderlyProfileMapper;
    private final ElderlyTagMapper elderlyTagMapper;
    private final HealthRecordMapper healthRecordMapper;
    private final MedicationRecordMapper medicationRecordMapper;
    private final QuickReplyMapper quickReplyMapper;
    private final QaKnowledgeMapper qaKnowledgeMapper;
    private final ServiceEvaluationMapper serviceEvaluationMapper;
    private final ChatPushService chatPushService;
    private final QaStatsRecorder statsRecorder;
    private final RedisUtil redisUtil;

    @Override
    public AgentStatusVO updateStatus(Long agentId, AgentStatusDTO dto) {
        int onlineStatus = resolveOnlineStatus(dto.getStatus());
        CsAgentStatus agentStatus = findByAgentId(agentId);
        if (agentStatus == null) {
            agentStatus = new CsAgentStatus();
            agentStatus.setAgentId(agentId);
            agentStatus.setOnlineStatus(onlineStatus);
            agentStatus.setCurrentCount(0);
            agentStatus.setMaxCount(DEFAULT_MAX_COUNT);
            agentStatus.setLastHeartbeat(LocalDateTime.now());
            csAgentStatusMapper.insert(agentStatus);
        } else {
            CsAgentStatus update = new CsAgentStatus();
            update.setId(agentStatus.getId());
            update.setOnlineStatus(onlineStatus);
            update.setLastHeartbeat(LocalDateTime.now());
            csAgentStatusMapper.updateById(update);
        }

        if (onlineStatus == STATUS_ONLINE) {
            redisUtil.stateSetAdd(RedisKeys.agentOnline(), String.valueOf(agentId));
        } else if (onlineStatus == STATUS_OFFLINE) {
            redisUtil.stateSetRemove(RedisKeys.agentOnline(), String.valueOf(agentId));
        }

        int onlineCount = redisUtil.stateSetMembers(RedisKeys.agentOnline()).size();
        return AgentStatusVO.builder()
                .status(dto.getStatus())
                .onlineStatus(onlineStatus)
                .currentCount(agentStatus.getCurrentCount())
                .maxCount(agentStatus.getMaxCount())
                .onlineCount(onlineCount)
                .build();
    }

    @Override
    public PageResult<AgentSessionVO> listSessions(Long agentId, String status, PageQuery query) {
        LambdaQueryWrapper<ChatSession> wrapper = new LambdaQueryWrapper<>();
        if ("waiting".equalsIgnoreCase(status)) {
            wrapper.eq(ChatSession::getStatus, SESSION_STATUS_QUEUE)
                    .orderByAsc(ChatSession::getCreateTime);
        } else if ("serving".equalsIgnoreCase(status)) {
            wrapper.eq(ChatSession::getAgentId, agentId)
                    .eq(ChatSession::getStatus, SESSION_STATUS_HUMAN)
                    .orderByDesc(ChatSession::getUpdateTime);
        } else if ("finished".equalsIgnoreCase(status)) {
            wrapper.eq(ChatSession::getAgentId, agentId)
                    .in(ChatSession::getStatus, SESSION_STATUS_FINISHED, SESSION_STATUS_TIMEOUT)
                    .orderByDesc(ChatSession::getEndTime);
        } else {
            throw new BizException(ResultCode.PARAM_ERROR, "status 只能是 waiting / serving / finished");
        }

        Page<ChatSession> page = new Page<>(query.getPage(), query.getSize());
        Page<ChatSession> result = chatSessionMapper.selectPage(page, wrapper);
        List<AgentSessionVO> records = new ArrayList<>();
        for (ChatSession session : result.getRecords()) {
            records.add(toAgentSessionVO(session));
        }
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public void accept(Long agentId, Long sessionId) {
        String lockKey = RedisKeys.lock(ACCEPT_LOCK_SCENE, sessionId);
        String token = redisUtil.tryLock(lockKey, Duration.ofSeconds(5));
        if (token == null) {
            throw new BizException(ResultCode.DUPLICATE_OPERATION, "会话正在被其他客服接入");
        }
        try {
            ChatSession session = chatSessionMapper.selectById(sessionId);
            if (session == null) {
                throw new BizException(ResultCode.SESSION_NOT_FOUND);
            }
            if (!Integer.valueOf(SESSION_STATUS_QUEUE).equals(session.getStatus())) {
                throw new BizException(ResultCode.SESSION_STATUS_INVALID, "该会话已被接入或已结束");
            }

            CsAgentStatus agentStatus = findByAgentId(agentId);
            if (agentStatus == null) {
                agentStatus = new CsAgentStatus();
                agentStatus.setAgentId(agentId);
                agentStatus.setOnlineStatus(STATUS_ONLINE);
                agentStatus.setCurrentCount(1);
                agentStatus.setMaxCount(DEFAULT_MAX_COUNT);
                agentStatus.setLastHeartbeat(LocalDateTime.now());
                csAgentStatusMapper.insert(agentStatus);
            } else {
                int currentCount = agentStatus.getCurrentCount() == null ? 0 : agentStatus.getCurrentCount();
                int maxCount = agentStatus.getMaxCount() == null ? DEFAULT_MAX_COUNT : agentStatus.getMaxCount();
                if (currentCount >= maxCount) {
                    throw new BizException(ResultCode.BIZ_ERROR, "当前接待会话数已满");
                }
                csAgentStatusMapper.update(null, new UpdateWrapper<CsAgentStatus>()
                        .setSql("current_count = current_count + 1")
                        .set("last_heartbeat", LocalDateTime.now())
                        .eq("agent_id", agentId));
            }

            ChatSession update = new ChatSession();
            update.setId(sessionId);
            update.setAgentId(agentId);
            update.setStatus(SESSION_STATUS_HUMAN);
            update.setSessionType(SESSION_TYPE_HUMAN);
            chatSessionMapper.updateById(update);

            redisUtil.stateListRemove(RedisKeys.chatQueue(), 0, String.valueOf(sessionId));

            ChatMessage systemMessage = insertSystemMessage(sessionId, "客服已接入，请描述您的问题");
            chatPushService.pushToUser(session.getUserId(), chatPushService.toPayload(systemMessage));

            statsRecorder.human();
        } finally {
            redisUtil.unlock(lockKey, token);
        }
    }

    @Override
    public void close(Long agentId, Long sessionId) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        if (!agentId.equals(session.getAgentId())) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(SESSION_STATUS_HUMAN).equals(session.getStatus())) {
            throw new BizException(ResultCode.SESSION_STATUS_INVALID, "当前会话不是进行中的人工会话");
        }

        ChatSession update = new ChatSession();
        update.setId(sessionId);
        update.setStatus(SESSION_STATUS_FINISHED);
        update.setEndTime(LocalDateTime.now());
        chatSessionMapper.updateById(update);

        csAgentStatusMapper.update(null, new UpdateWrapper<CsAgentStatus>()
                .setSql("current_count = GREATEST(current_count - 1, 0)")
                .eq("agent_id", agentId));

        ChatMessage systemMessage = insertSystemMessage(sessionId, "本次服务已结束，请对服务进行评价");
        chatPushService.pushToUser(session.getUserId(), chatPushService.toPayload(systemMessage));
    }

    @Override
    public AgentUserProfileVO getUserProfile(Long agentId, Long sessionId) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BizException(ResultCode.SESSION_NOT_FOUND);
        }
        if (session.getAgentId() == null || !agentId.equals(session.getAgentId())) {
            throw new BizException(ResultCode.FORBIDDEN, "仅会话接待客服可查看用户画像");
        }

        SysUser user = sysUserMapper.selectById(session.getUserId());
        AgentUserProfileVO.UserBrief brief = null;
        if (user != null) {
            brief = AgentUserProfileVO.UserBrief.builder()
                    .id(user.getId())
                    .username(maskPhone(user.getUsername()))
                    .realName(user.getRealName())
                    .phone(maskPhone(user.getPhone()))
                    .avatar(user.getAvatar())
                    .build();
        }

        ElderlyProfile profile = elderlyProfileMapper.selectOne(new LambdaQueryWrapper<ElderlyProfile>()
                .eq(ElderlyProfile::getUserId, session.getUserId())
                .last("limit 1"));
        List<ElderlyTag> tags = new ArrayList<>();
        List<HealthRecord> healthRecords = new ArrayList<>();
        List<MedicationRecord> medications = new ArrayList<>();
        if (profile != null) {
            tags = elderlyTagMapper.selectList(new LambdaQueryWrapper<ElderlyTag>()
                    .eq(ElderlyTag::getElderlyId, profile.getId()));
            healthRecords = healthRecordMapper.selectList(new LambdaQueryWrapper<HealthRecord>()
                    .eq(HealthRecord::getElderlyId, profile.getId())
                    .orderByDesc(HealthRecord::getRecordDate)
                    .last("limit 3"));
            medications = medicationRecordMapper.selectList(new LambdaQueryWrapper<MedicationRecord>()
                    .eq(MedicationRecord::getElderlyId, profile.getId())
                    .orderByDesc(MedicationRecord::getStartDate)
                    .last("limit 3"));
        }

        return AgentUserProfileVO.builder()
                .user(brief)
                .profile(profile)
                .tags(tags)
                .recentHealthRecords(healthRecords)
                .recentMedications(medications)
                .build();
    }

    @Override
    public List<QuickReply> listQuickReplies(Long agentId) {
        return quickReplyMapper.selectList(new LambdaQueryWrapper<QuickReply>()
                .eq(QuickReply::getOwnerId, agentId)
                .orderByAsc(QuickReply::getSort)
                .orderByDesc(QuickReply::getCreateTime));
    }

    @Override
    public Long createQuickReply(Long agentId, QuickReplyDTO dto) {
        QuickReply quickReply = new QuickReply();
        quickReply.setOwnerId(agentId);
        quickReply.setTitle(dto.getTitle());
        quickReply.setContent(dto.getContent());
        quickReply.setCategory(dto.getCategory());
        quickReply.setSort(dto.getSort() == null ? 0 : dto.getSort());
        quickReply.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        quickReply.setUseCount(0);
        quickReplyMapper.insert(quickReply);
        return quickReply.getId();
    }

    @Override
    public void updateQuickReply(Long agentId, Long id, QuickReplyDTO dto) {
        QuickReply quickReply = quickReplyMapper.selectById(id);
        if (quickReply == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "话术不存在");
        }
        if (!agentId.equals(quickReply.getOwnerId())) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        QuickReply update = new QuickReply();
        update.setId(id);
        update.setTitle(dto.getTitle());
        update.setContent(dto.getContent());
        update.setCategory(dto.getCategory());
        update.setSort(dto.getSort());
        update.setStatus(dto.getStatus());
        quickReplyMapper.updateById(update);
    }

    @Override
    public void deleteQuickReply(Long agentId, Long id) {
        QuickReply quickReply = quickReplyMapper.selectById(id);
        if (quickReply == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "话术不存在");
        }
        if (!agentId.equals(quickReply.getOwnerId())) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        quickReplyMapper.deleteById(id);
    }

    @Override
    public List<KnowledgeItemVO> searchKnowledge(String keyword) {
        LambdaQueryWrapper<QaKnowledge> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(QaKnowledge::getStatus, 1)
                .eq(QaKnowledge::getAuditStatus, 1);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(nested -> nested.like(QaKnowledge::getQuestion, keyword)
                    .or().like(QaKnowledge::getSimilarQuestions, keyword)
                    .or().like(QaKnowledge::getKeywords, keyword));
        }
        wrapper.orderByDesc(QaKnowledge::getHitCount).last("limit 10");
        List<QaKnowledge> knowledgeList = qaKnowledgeMapper.selectList(wrapper);
        List<KnowledgeItemVO> result = new ArrayList<>();
        for (QaKnowledge knowledge : knowledgeList) {
            result.add(KnowledgeItemVO.builder()
                    .id(knowledge.getId())
                    .question(knowledge.getQuestion())
                    .answer(knowledge.getAnswer())
                    .build());
        }
        return result;
    }

    @Override
    public PageResult<AgentEvaluationVO> listEvaluations(Long agentId, PageQuery query) {
        Page<ServiceEvaluation> page = new Page<>(query.getPage(), query.getSize());
        Page<ServiceEvaluation> result = serviceEvaluationMapper.selectPage(page,
                new LambdaQueryWrapper<ServiceEvaluation>()
                        .eq(ServiceEvaluation::getAgentId, agentId)
                        .orderByDesc(ServiceEvaluation::getCreateTime));
        List<AgentEvaluationVO> records = new ArrayList<>();
        for (ServiceEvaluation evaluation : result.getRecords()) {
            ChatSession session = chatSessionMapper.selectById(evaluation.getSessionId());
            SysUser user = sysUserMapper.selectById(evaluation.getUserId());
            String userName = user == null ? null
                    : (StringUtils.hasText(user.getRealName()) ? user.getRealName() : maskPhone(user.getUsername()));
            records.add(AgentEvaluationVO.builder()
                    .id(evaluation.getId())
                    .sessionId(evaluation.getSessionId())
                    .sessionNo(session == null ? null : session.getSessionNo())
                    .userId(evaluation.getUserId())
                    .userName(userName)
                    .score(evaluation.getScore())
                    .comment(evaluation.getComment())
                    .createTime(evaluation.getCreateTime())
                    .build());
        }
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private AgentSessionVO toAgentSessionVO(ChatSession session) {
        ChatMessage lastMessage = chatMessageMapper.selectOne(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, session.getId())
                .orderByDesc(ChatMessage::getId)
                .last("limit 1"));
        Long unreadCount = chatMessageMapper.selectCount(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, session.getId())
                .eq(ChatMessage::getSenderType, SENDER_USER)
                .eq(ChatMessage::getReadFlag, 0));

        SysUser user = sysUserMapper.selectById(session.getUserId());
        LocalDateTime start = session.getStartTime() != null ? session.getStartTime() : session.getCreateTime();
        long waitMinutes = start == null ? 0L : Math.max(0L, Duration.between(start, LocalDateTime.now()).toMinutes());
        boolean waiting = Integer.valueOf(SESSION_STATUS_QUEUE).equals(session.getStatus());
        boolean timeout = waiting && waitMinutes >= WAIT_TIMEOUT_MINUTES;

        return AgentSessionVO.builder()
                .id(session.getId())
                .sessionNo(session.getSessionNo())
                .userId(session.getUserId())
                .username(user == null ? null : maskPhone(user.getUsername()))
                .realName(user == null ? null : user.getRealName())
                .status(session.getStatus())
                .transferReason(session.getTransferReason())
                .aiSummary(session.getAiSummary())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .createTime(session.getCreateTime())
                .lastMessage(lastMessage == null ? null : truncate(lastMessage.getContent()))
                .lastMessageTime(lastMessage == null ? null : lastMessage.getCreateTime())
                .unreadCount(unreadCount == null ? 0L : unreadCount)
                .rating(session.getRating())
                .waitMinutes(waitMinutes)
                .timeout(timeout)
                .build();
    }

    private ChatMessage insertSystemMessage(Long sessionId, String content) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setSenderType(SENDER_SYSTEM);
        message.setContentType(1);
        message.setContent(content);
        message.setReadFlag(0);
        chatMessageMapper.insert(message);
        return message;
    }

    private CsAgentStatus findByAgentId(Long agentId) {
        return csAgentStatusMapper.selectOne(new LambdaQueryWrapper<CsAgentStatus>()
                .eq(CsAgentStatus::getAgentId, agentId)
                .last("limit 1"));
    }

    private int resolveOnlineStatus(String status) {
        if ("online".equalsIgnoreCase(status)) {
            return STATUS_ONLINE;
        }
        if ("busy".equalsIgnoreCase(status)) {
            return STATUS_BUSY;
        }
        if ("offline".equalsIgnoreCase(status)) {
            return STATUS_OFFLINE;
        }
        throw new BizException(ResultCode.PARAM_ERROR, "状态只能是 online / busy / offline");
    }

    private String maskPhone(String value) {
        if (!StringUtils.hasText(value) || value.length() < 7) {
            return value;
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }

    private String truncate(String text) {
        if (!StringUtils.hasText(text)) {
            return text;
        }
        return text.length() > MAX_MESSAGE_LENGTH ? text.substring(0, MAX_MESSAGE_LENGTH) : text;
    }
}
