package com.eldercare.module.chat.service;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.module.chat.dto.ChatAskDTO;
import com.eldercare.module.chat.dto.ChatSessionCreateDTO;
import com.eldercare.module.chat.dto.EvaluationDTO;
import com.eldercare.module.chat.dto.FavoriteQuestionDTO;
import com.eldercare.module.chat.dto.FeedbackDTO;
import com.eldercare.module.chat.dto.TransferDTO;
import com.eldercare.module.chat.entity.ChatFavoriteQuestion;
import com.eldercare.module.chat.vo.ChatMessageVO;
import com.eldercare.module.chat.vo.ChatSessionCreateVO;
import com.eldercare.module.chat.vo.ChatSessionVO;
import com.eldercare.module.chat.vo.HotQuestionVO;
import com.eldercare.module.chat.vo.SimilarQuestionVO;
import com.eldercare.module.chat.vo.TransferVO;
import com.eldercare.module.profile.entity.DietRecipe;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 老人端智能问答服务。
 */
public interface ChatService {

    /**
     * 创建或复用最近一条 AI 会话。
     */
    ChatSessionCreateVO createOrReuseSession(Long userId, ChatSessionCreateDTO dto);

    /**
     * 提问并以 SSE 流式返回。
     */
    SseEmitter ask(Long userId, ChatAskDTO dto);

    /**
     * 我的会话分页。
     */
    PageResult<ChatSessionVO> listSessions(Long userId, PageQuery query);

    /**
     * 查询单个会话详情，供老人端轮询客服接入状态。
     */
    ChatSessionVO getSession(Long userId, Long sessionId);

    /**
     * 会话消息分页，按发送时间正序返回。
     */
    PageResult<ChatMessageVO> listMessages(Long userId, Long sessionId, PageQuery query);

    /**
     * 转人工，写入排队队列或留言。
     */
    TransferVO transfer(Long userId, Long sessionId, TransferDTO dto);

    /**
     * 热门问题。
     */
    List<HotQuestionVO> listHotQuestions(int limit);

    /**
     * 相似问法推荐。
     */
    List<SimilarQuestionVO> listSimilarQuestions(String question);

    /**
     * 我的常用问题收藏分页。
     */
    PageResult<ChatFavoriteQuestion> listFavorites(Long userId, PageQuery query);

    /**
     * 收藏常用问题，重复收藏幂等。
     */
    Long addFavorite(Long userId, FavoriteQuestionDTO dto);

    /**
     * 取消收藏，校验归属。
     */
    void removeFavorite(Long userId, Long id);

    /**
     * 按关键词与健康标签筛选菜谱。
     */
    PageResult<DietRecipe> listRecipes(PageQuery query, String keyword, String tag);

    /**
     * 提交服务评价，每个会话只能评价一次。
     */
    void evaluate(Long userId, Long sessionId, EvaluationDTO dto);

    /**
     * 对 AI 回答点赞或点踩，同一用户对同一消息重复提交时覆盖旧反馈。
     */
    void submitFeedback(Long userId, Long messageId, FeedbackDTO dto);
}
