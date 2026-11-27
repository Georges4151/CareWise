import request from '@/utils/request'
import { askQuestionStream } from '@/utils/sse'

/** 创建或复用会话，返回 { sessionId, sessionNo, status } */
export function createSession(data) {
  return request.post('/chat/session', data)
}

/**
 * 提问（SSE 流式）。
 * 返回 { abort }，事件回调通过 handlers.onMeta / onDelta / onDone / onError 传入。
 */
export function askQuestion(data, handlers = {}) {
  return askQuestionStream({
    sessionId: data.sessionId,
    question: data.question,
    ...handlers
  })
}

/** 我的会话分页 */
export function listSessions(params) {
  return request.get('/chat/sessions', { params })
}

/** 单个会话详情（含状态与接待客服），供老人端轮询 */
export function getSessionDetail(id) {
  return request.get(`/chat/sessions/${id}`)
}

/** 会话消息分页，按发送时间正序 */
export function listSessionMessages(sessionId, params) {
  return request.get(`/chat/sessions/${sessionId}/messages`, { params })
}

/** 转人工（reason、requestId），返回排队信息 */
export function transferToAgent(sessionId, data) {
  return request.post(`/chat/sessions/${sessionId}/transfer`, data)
}

/** 热门问题 */
export function listHotQuestions(limit = 8) {
  return request.get('/chat/hot-questions', { params: { limit } })
}

/** 根据输入返回相似问法 */
export function listSimilarQuestions(question) {
  return request.post('/chat/similar-questions', { question })
}

/** 我的常用问题收藏分页 */
export function listFavoriteQuestions(params) {
  return request.get('/chat/favorite-questions', { params })
}

/** 收藏常用问题 */
export function addFavoriteQuestion(data) {
  return request.post('/chat/favorite-questions', data)
}

/** 取消收藏常用问题 */
export function removeFavoriteQuestion(id) {
  return request.delete(`/chat/favorite-questions/${id}`)
}

/** 按关键词与健康标签筛选菜谱（page、size、keyword、tag） */
export function listRecipes(params) {
  return request.get('/chat/recipes', { params })
}

/** 提交服务评价（rating、content、tags） */
export function submitEvaluation(sessionId, data) {
  return request.post(`/chat/sessions/${sessionId}/evaluation`, data)
}

/** 提交 AI 回答反馈（rating: 1 有用 / -1 没用，reason、remark 可选） */
export function submitMessageFeedback(messageId, data) {
  return request.post(`/chat/messages/${messageId}/feedback`, data)
}
