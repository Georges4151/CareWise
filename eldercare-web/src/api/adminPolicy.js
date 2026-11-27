import request from '@/utils/request'

/** 后台政策分页（status：0草稿 1待审核 2已发布 3已下架，categoryId、keyword、page、size） */
export function listAdminPolicies(params) {
  return request.get('/admin/policy/items', { params })
}

/** 后台政策详情（返回完整字段，用于编辑回填与查看） */
export function getAdminPolicyDetail(id) {
  return request.get(`/admin/policy/items/${id}`)
}

/** 新增政策（草稿或提交审核） */
export function createAdminPolicy(data) {
  return request.post('/admin/policy/items', data)
}

/** 编辑政策 */
export function updateAdminPolicy(id, data) {
  return request.put(`/admin/policy/items/${id}`, data)
}

/** 审核政策（pass=true 通过，pass=false 驳回并填写 reason） */
export function auditAdminPolicy(id, data) {
  return request.put(`/admin/policy/items/${id}/audit`, data)
}

/** 下架政策 */
export function offlineAdminPolicy(id) {
  return request.put(`/admin/policy/items/${id}/offline`)
}

/** 抓取任务列表 */
export function listCrawlTasks() {
  return request.get('/admin/policy/tasks')
}

/** 新增抓取任务 */
export function createCrawlTask(data) {
  return request.post('/admin/policy/tasks', data)
}

/** 修改抓取任务 */
export function updateCrawlTask(id, data) {
  return request.put(`/admin/policy/tasks/${id}`, data)
}

/** 删除抓取任务 */
export function deleteCrawlTask(id) {
  return request.delete(`/admin/policy/tasks/${id}`)
}

/** 立即执行抓取任务 */
export function runCrawlTask(id) {
  return request.post(`/admin/policy/tasks/${id}/run`)
}

/** 抓取草稿分页（status：0未处理 1已入库 2已忽略） */
export function listPolicyDrafts(params) {
  return request.get('/admin/policy/drafts', { params })
}

/** 采纳抓取草稿生成政策草稿（categoryId、interpret 可选） */
export function adoptPolicyDraft(id, data) {
  return request.put(`/admin/policy/drafts/${id}/adopt`, data)
}
