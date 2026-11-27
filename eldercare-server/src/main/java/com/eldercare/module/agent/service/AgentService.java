package com.eldercare.module.agent.service;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.module.agent.dto.AgentStatusDTO;
import com.eldercare.module.agent.dto.QuickReplyDTO;
import com.eldercare.module.agent.entity.QuickReply;
import com.eldercare.module.agent.vo.AgentEvaluationVO;
import com.eldercare.module.agent.vo.AgentSessionVO;
import com.eldercare.module.agent.vo.AgentStatusVO;
import com.eldercare.module.agent.vo.AgentUserProfileVO;
import com.eldercare.module.agent.vo.KnowledgeItemVO;

import java.util.List;

/**
 * 客服坐席服务。
 */
public interface AgentService {

    /**
     * 切换在线状态。
     */
    AgentStatusVO updateStatus(Long agentId, AgentStatusDTO dto);

    /**
     * 工作台会话列表：waiting / serving / finished。
     */
    PageResult<AgentSessionVO> listSessions(Long agentId, String status, PageQuery query);

    /**
     * 接入排队中的会话。
     */
    void accept(Long agentId, Long sessionId);

    /**
     * 结束人工会话。
     */
    void close(Long agentId, Long sessionId);

    /**
     * 查看会话对应的用户画像。
     */
    AgentUserProfileVO getUserProfile(Long agentId, Long sessionId);

    /**
     * 我的快捷话术。
     */
    List<QuickReply> listQuickReplies(Long agentId);

    /**
     * 新增快捷话术。
     */
    Long createQuickReply(Long agentId, QuickReplyDTO dto);

    /**
     * 修改快捷话术。
     */
    void updateQuickReply(Long agentId, Long id, QuickReplyDTO dto);

    /**
     * 删除快捷话术。
     */
    void deleteQuickReply(Long agentId, Long id);

    /**
     * 知识库检索，辅助客服回答。
     */
    List<KnowledgeItemVO> searchKnowledge(String keyword);

    /**
     * 我的评价列表。
     */
    PageResult<AgentEvaluationVO> listEvaluations(Long agentId, PageQuery query);
}
