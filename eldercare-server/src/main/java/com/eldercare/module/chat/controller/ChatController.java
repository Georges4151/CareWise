package com.eldercare.module.chat.controller;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.chat.dto.ChatAskDTO;
import com.eldercare.module.chat.dto.ChatSendDTO;
import com.eldercare.module.chat.dto.ChatSessionCreateDTO;
import com.eldercare.module.chat.dto.EvaluationDTO;
import com.eldercare.module.chat.dto.FavoriteQuestionDTO;
import com.eldercare.module.chat.dto.FeedbackDTO;
import com.eldercare.module.chat.dto.SimilarQuestionDTO;
import com.eldercare.module.chat.dto.TransferDTO;
import com.eldercare.module.chat.entity.ChatFavoriteQuestion;
import com.eldercare.module.chat.service.ChatService;
import com.eldercare.module.chat.support.HumanChatSender;
import com.eldercare.module.chat.vo.ChatMessageVO;
import com.eldercare.module.chat.vo.ChatSessionCreateVO;
import com.eldercare.module.chat.vo.ChatSessionVO;
import com.eldercare.module.chat.vo.HotQuestionVO;
import com.eldercare.module.chat.vo.SimilarQuestionVO;
import com.eldercare.module.chat.vo.TransferVO;
import com.eldercare.module.profile.entity.DietRecipe;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * 老人端智能问答接口。
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final HumanChatSender humanChatSender;

    /**
     * 创建或复用会话。
     */
    @PostMapping("/session")
    public Result<ChatSessionCreateVO> createSession(@RequestBody(required = false) ChatSessionCreateDTO dto) {
        return Result.ok(chatService.createOrReuseSession(SecurityUtil.getUserId(), dto));
    }

    /**
     * 提问，SSE 流式返回。事件顺序：meta → delta（多次）→ done；异常时发送 error。
     */
    @PostMapping(value = "/ask", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter ask(@RequestBody @Valid ChatAskDTO dto) {
        return chatService.ask(SecurityUtil.getUserId(), dto);
    }

    /**
     * 我的会话分页。
     */
    @GetMapping("/sessions")
    public Result<PageResult<ChatSessionVO>> listSessions(PageQuery query) {
        return Result.ok(chatService.listSessions(SecurityUtil.getUserId(), query));
    }

    /**
     * 查询单个会话详情，供老人端轮询客服接入状态。
     */
    @GetMapping("/sessions/{id}")
    public Result<ChatSessionVO> getSession(@PathVariable Long id) {
        return Result.ok(chatService.getSession(SecurityUtil.getUserId(), id));
    }

    /**
     * 会话消息分页，按发送时间正序返回。
     */
    @GetMapping("/sessions/{id}/messages")
    public Result<PageResult<ChatMessageVO>> listMessages(@PathVariable Long id, PageQuery query) {
        return Result.ok(chatService.listMessages(SecurityUtil.getUserId(), id, query));
    }

    /**
     * 以 HTTP 方式发送人工会话消息，WebSocket 不可用时的小程序兜底通道。
     */
    @PostMapping("/sessions/{id}/messages")
    public Result<Map<String, Object>> sendMessage(@PathVariable Long id, @RequestBody @Valid ChatSendDTO dto) {
        Map<String, Object> payload = humanChatSender.send(
                SecurityUtil.getUserId(), id, dto.getContent(), dto.getType());
        if (payload == null) {
            return Result.fail(ResultCode.SESSION_STATUS_INVALID);
        }
        return Result.ok(payload);
    }

    /**
     * 转人工。
     */
    @PostMapping("/sessions/{id}/transfer")
    public Result<TransferVO> transfer(@PathVariable Long id, @RequestBody @Valid TransferDTO dto) {
        return Result.ok(chatService.transfer(SecurityUtil.getUserId(), id, dto));
    }

    /**
     * 热门问题。
     */
    @GetMapping("/hot-questions")
    public Result<List<HotQuestionVO>> hotQuestions(@RequestParam(defaultValue = "8") int limit) {
        return Result.ok(chatService.listHotQuestions(limit));
    }

    /**
     * 相似问法推荐。
     */
    @PostMapping("/similar-questions")
    public Result<List<SimilarQuestionVO>> similarQuestions(@RequestBody @Valid SimilarQuestionDTO dto) {
        return Result.ok(chatService.listSimilarQuestions(dto.getQuestion()));
    }

    /**
     * 我的常用问题收藏。
     */
    @GetMapping("/favorite-questions")
    public Result<PageResult<ChatFavoriteQuestion>> listFavorites(PageQuery query) {
        return Result.ok(chatService.listFavorites(SecurityUtil.getUserId(), query));
    }

    /**
     * 收藏常用问题。
     */
    @PostMapping("/favorite-questions")
    public Result<Long> addFavorite(@RequestBody @Valid FavoriteQuestionDTO dto) {
        return Result.ok(chatService.addFavorite(SecurityUtil.getUserId(), dto));
    }

    /**
     * 取消收藏。
     */
    @DeleteMapping("/favorite-questions/{id}")
    public Result<Void> removeFavorite(@PathVariable Long id) {
        chatService.removeFavorite(SecurityUtil.getUserId(), id);
        return Result.ok();
    }

    /**
     * 按关键词与健康标签筛选菜谱。
     */
    @GetMapping("/recipes")
    public Result<PageResult<DietRecipe>> listRecipes(PageQuery query,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) String tag) {
        return Result.ok(chatService.listRecipes(query, keyword, tag));
    }

    /**
     * 提交服务评价。
     */
    @PostMapping("/sessions/{id}/evaluation")
    public Result<Void> evaluate(@PathVariable Long id, @RequestBody @Valid EvaluationDTO dto) {
        chatService.evaluate(SecurityUtil.getUserId(), id, dto);
        return Result.ok();
    }

    /**
     * 对 AI 回答点赞或点踩，同一用户重复提交时覆盖旧反馈。
     */
    @PostMapping("/messages/{messageId}/feedback")
    public Result<Void> feedback(@PathVariable Long messageId, @RequestBody @Valid FeedbackDTO dto) {
        chatService.submitFeedback(SecurityUtil.getUserId(), messageId, dto);
        return Result.ok();
    }
}
