import request from '@/utils/request'

/** 切换客服在线状态（online / busy / offline），返回状态与接待数 */
export function updateAgentStatus(status) {
  return request.put('/agent/status', { status })
}

/** 工作台会话列表（status：waiting / serving / finished，page、size） */
export function listAgentSessions(params) {
  return request.get('/agent/sessions', { params })
}

/** 接入排队中的会话 */
export function acceptSession(sessionId) {
  return request.post(`/agent/sessions/${sessionId}/accept`)
}

/** 结束人工会话 */
export function closeSession(sessionId) {
  return request.post(`/agent/sessions/${sessionId}/close`)
}

/** 查看会话用户画像 */
export function getSessionUserProfile(sessionId) {
  return request.get(`/agent/sessions/${sessionId}/user-profile`)
}

/** 我的快捷话术列表 */
export function listQuickReplies() {
  return request.get('/agent/quick-replies')
}

/** 新增快捷话术（title、content、category、sort、status） */
export function createQuickReply(data) {
  return request.post('/agent/quick-replies', data)
}

/** 修改快捷话术 */
export function updateQuickReply(id, data) {
  return request.put(`/agent/quick-replies/${id}`, data)
}

/** 删除快捷话术 */
export function deleteQuickReply(id) {
  return request.delete(`/agent/quick-replies/${id}`)
}

/** 知识库检索，辅助客服回答 */
export function searchAgentKnowledge(keyword) {
  return request.get('/agent/knowledge/search', { params: { keyword } })
}

/** 我的评价列表分页 */
export function listAgentEvaluations(params) {
  return request.get('/agent/evaluations', { params })
}
