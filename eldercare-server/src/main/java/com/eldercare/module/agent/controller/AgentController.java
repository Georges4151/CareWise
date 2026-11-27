package com.eldercare.module.agent.controller;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.agent.dto.AgentStatusDTO;
import com.eldercare.module.agent.dto.QuickReplyDTO;
import com.eldercare.module.agent.entity.QuickReply;
import com.eldercare.module.agent.service.AgentService;
import com.eldercare.module.agent.vo.AgentEvaluationVO;
import com.eldercare.module.agent.vo.AgentSessionVO;
import com.eldercare.module.agent.vo.AgentStatusVO;
import com.eldercare.module.agent.vo.AgentUserProfileVO;
import com.eldercare.module.agent.vo.KnowledgeItemVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 客服坐席接口。
 */
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    /**
     * 切换在线状态。
     */
    @PutMapping("/status")
    public Result<AgentStatusVO> updateStatus(@RequestBody @Valid AgentStatusDTO dto) {
        return Result.ok(agentService.updateStatus(SecurityUtil.getUserId(), dto));
    }

    /**
     * 工作台会话列表，status 取 waiting / serving / finished。
     */
    @GetMapping("/sessions")
    public Result<PageResult<AgentSessionVO>> listSessions(
            @RequestParam(defaultValue = "waiting") String status, PageQuery query) {
        return Result.ok(agentService.listSessions(SecurityUtil.getUserId(), status, query));
    }

    /**
     * 接入排队中的会话。
     */
    @PostMapping("/sessions/{id}/accept")
    public Result<Void> accept(@PathVariable Long id) {
        agentService.accept(SecurityUtil.getUserId(), id);
        return Result.ok();
    }

    /**
     * 结束人工会话。
     */
    @PostMapping("/sessions/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        agentService.close(SecurityUtil.getUserId(), id);
        return Result.ok();
    }

    /**
     * 查看会话用户画像。
     */
    @GetMapping("/sessions/{id}/user-profile")
    public Result<AgentUserProfileVO> userProfile(@PathVariable Long id) {
        return Result.ok(agentService.getUserProfile(SecurityUtil.getUserId(), id));
    }

    /**
     * 我的快捷话术。
     */
    @GetMapping("/quick-replies")
    public Result<List<QuickReply>> listQuickReplies() {
        return Result.ok(agentService.listQuickReplies(SecurityUtil.getUserId()));
    }

    /**
     * 新增快捷话术。
     */
    @PostMapping("/quick-replies")
    public Result<Long> createQuickReply(@RequestBody @Valid QuickReplyDTO dto) {
        return Result.ok(agentService.createQuickReply(SecurityUtil.getUserId(), dto));
    }

    /**
     * 修改快捷话术。
     */
    @PutMapping("/quick-replies/{id}")
    public Result<Void> updateQuickReply(@PathVariable Long id, @RequestBody @Valid QuickReplyDTO dto) {
        agentService.updateQuickReply(SecurityUtil.getUserId(), id, dto);
        return Result.ok();
    }

    /**
     * 删除快捷话术。
     */
    @DeleteMapping("/quick-replies/{id}")
    public Result<Void> deleteQuickReply(@PathVariable Long id) {
        agentService.deleteQuickReply(SecurityUtil.getUserId(), id);
        return Result.ok();
    }

    /**
     * 知识库检索，辅助客服回答。
     */
    @GetMapping("/knowledge/search")
    public Result<List<KnowledgeItemVO>> searchKnowledge(@RequestParam(required = false) String keyword) {
        return Result.ok(agentService.searchKnowledge(keyword));
    }

    /**
     * 我的评价列表。
     */
    @GetMapping("/evaluations")
    public Result<PageResult<AgentEvaluationVO>> listEvaluations(PageQuery query) {
        return Result.ok(agentService.listEvaluations(SecurityUtil.getUserId(), query));
    }
}
