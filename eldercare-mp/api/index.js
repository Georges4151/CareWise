const { request, uploadFile } = require('../utils/request')

/* ==================== 账号 ==================== */

function login(data) {
  return request({ url: '/api/auth/login', method: 'POST', data, auth: false })
}

function register(data) {
  return request({ url: '/api/auth/register', method: 'POST', data, auth: false })
}

function logout() {
  return request({ url: '/api/auth/logout', method: 'POST' })
}

function changePassword(data) {
  return request({ url: '/api/auth/password', method: 'PUT', data })
}

/* ==================== 问答 ==================== */

function createSession(data) {
  return request({ url: '/api/chat/session', method: 'POST', data: data || {} })
}

function listSessions(params) {
  return request({ url: '/api/chat/sessions', data: params })
}

function getSessionDetail(id) {
  return request({ url: '/api/chat/sessions/' + id })
}

function listSessionMessages(id, params) {
  return request({ url: '/api/chat/sessions/' + id + '/messages', data: params })
}

function transferToAgent(id, data) {
  return request({ url: '/api/chat/sessions/' + id + '/transfer', method: 'POST', data })
}

function sendHumanMessage(id, content) {
  return request({
    url: '/api/chat/sessions/' + id + '/messages',
    method: 'POST',
    data: { content, type: 1 }
  })
}

function submitEvaluation(id, data) {
  return request({ url: '/api/chat/sessions/' + id + '/evaluation', method: 'POST', data })
}

function submitMessageFeedback(messageId, data) {
  return request({ url: '/api/chat/messages/' + messageId + '/feedback', method: 'POST', data })
}

function listHotQuestions(limit) {
  return request({ url: '/api/chat/hot-questions', data: { limit: limit || 8 } })
}

function listSimilarQuestions(question) {
  return request({ url: '/api/chat/similar-questions', method: 'POST', data: { question } })
}

function listFavoriteQuestions(params) {
  return request({ url: '/api/chat/favorite-questions', data: params })
}

function addFavoriteQuestion(data) {
  return request({ url: '/api/chat/favorite-questions', method: 'POST', data })
}

function removeFavoriteQuestion(id) {
  return request({ url: '/api/chat/favorite-questions/' + id, method: 'DELETE' })
}

function listRecipes(params) {
  return request({ url: '/api/chat/recipes', data: params })
}

/* ==================== 政策 ==================== */

function listPolicyCategories() {
  return request({ url: '/api/policy/categories' })
}

function listPolicies(params) {
  return request({ url: '/api/policy/list', data: params })
}

function getPolicyDetail(id) {
  return request({ url: '/api/policy/' + id })
}

function listLatestPolicies(limit) {
  return request({ url: '/api/policy/latest', data: { limit: limit || 5 } })
}

function favoritePolicy(id) {
  return request({ url: '/api/policy/' + id + '/favorite', method: 'POST' })
}

function unfavoritePolicy(id) {
  return request({ url: '/api/policy/' + id + '/favorite', method: 'DELETE' })
}

function listFavoritePolicies(params) {
  return request({ url: '/api/policy/favorites', data: params })
}

function listPolicyHistory(params) {
  return request({ url: '/api/policy/history', data: params })
}

function clearPolicyHistory() {
  return request({ url: '/api/policy/history', method: 'DELETE' })
}

/* ==================== 档案与健康 ==================== */

function getProfileMe() {
  return request({ url: '/api/profile/me' })
}

function updateProfileMe(data) {
  return request({ url: '/api/profile/me', method: 'PUT', data })
}

function listHealthRecords(params) {
  return request({ url: '/api/profile/health-records', data: params })
}

function createHealthRecord(data) {
  return request({ url: '/api/profile/health-records', method: 'POST', data })
}

function updateHealthRecord(id, data) {
  return request({ url: '/api/profile/health-records/' + id, method: 'PUT', data })
}

function deleteHealthRecord(id) {
  return request({ url: '/api/profile/health-records/' + id, method: 'DELETE' })
}

function listMedications(params) {
  return request({ url: '/api/profile/medications', data: params })
}

function createMedication(data) {
  return request({ url: '/api/profile/medications', method: 'POST', data })
}

function updateMedication(id, data) {
  return request({ url: '/api/profile/medications/' + id, method: 'PUT', data })
}

function deleteMedication(id) {
  return request({ url: '/api/profile/medications/' + id, method: 'DELETE' })
}

function getDietPreference() {
  return request({ url: '/api/profile/diet-preference' })
}

function saveDietPreference(data) {
  return request({ url: '/api/profile/diet-preference', method: 'PUT', data })
}

function listTags(params) {
  return request({ url: '/api/profile/tags', data: params })
}

function createTag(data) {
  return request({ url: '/api/profile/tags', method: 'POST', data })
}

/* ==================== 通知 ==================== */

function listNotices(params) {
  return request({ url: '/api/notice/list', data: params })
}

function getUnreadCount() {
  return request({ url: '/api/notice/unread-count' })
}

function markNoticeRead(id) {
  return request({ url: '/api/notice/' + id + '/read', method: 'PUT' })
}

function markAllNoticesRead() {
  return request({ url: '/api/notice/read-all', method: 'PUT' })
}

module.exports = {
  login,
  register,
  logout,
  changePassword,
  createSession,
  listSessions,
  getSessionDetail,
  listSessionMessages,
  transferToAgent,
  sendHumanMessage,
  submitEvaluation,
  listHotQuestions,
  listSimilarQuestions,
  listFavoriteQuestions,
  addFavoriteQuestion,
  removeFavoriteQuestion,
  listRecipes,
  listPolicyCategories,
  listPolicies,
  getPolicyDetail,
  listLatestPolicies,
  favoritePolicy,
  unfavoritePolicy,
  listFavoritePolicies,
  listPolicyHistory,
  clearPolicyHistory,
  getProfileMe,
  updateProfileMe,
  listHealthRecords,
  createHealthRecord,
  updateHealthRecord,
  deleteHealthRecord,
  listMedications,
  createMedication,
  updateMedication,
  deleteMedication,
  getDietPreference,
  saveDietPreference,
  listTags,
  createTag,
  listNotices,
  getUnreadCount,
  markNoticeRead,
  markAllNoticesRead,
  uploadFile
}
