import request from '@/utils/request'

/** 政策分类树 */
export function listPolicyCategories() {
  return request.get('/policy/categories')
}

/** 政策条件分页（categoryId、keyword、province、startDate、endDate、page、size） */
export function listPolicies(params) {
  return request.get('/policy/list', { params })
}

/** 政策详情（原文 + 解读），同时记录浏览 */
export function getPolicyDetail(id) {
  return request.get(`/policy/${id}`)
}

/** 最新政策 */
export function listLatestPolicies(limit = 5) {
  return request.get('/policy/latest', { params: { limit } })
}

/** 收藏政策 */
export function favoritePolicy(id) {
  return request.post(`/policy/${id}/favorite`)
}

/** 取消收藏政策 */
export function unfavoritePolicy(id) {
  return request.delete(`/policy/${id}/favorite`)
}

/** 我的收藏分页 */
export function listFavoritePolicies(params) {
  return request.get('/policy/favorites', { params })
}

/** 我的浏览记录分页 */
export function listPolicyHistory(params) {
  return request.get('/policy/history', { params })
}

/** 清空浏览记录 */
export function clearPolicyHistory() {
  return request.delete('/policy/history')
}
