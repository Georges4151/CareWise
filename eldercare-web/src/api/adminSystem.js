import request from '@/utils/request'

/** 用户/客服分页（roleCode、keyword、status、page、size） */
export function listAdminUsers(params) {
  return request.get('/admin/users', { params })
}

/** 新增客服/管理员账号 */
export function createAdminUser(data) {
  return request.post('/admin/users', data)
}

/** 启用/停用账号（status：0停用 1正常） */
export function updateAdminUserStatus(id, status) {
  return request.put(`/admin/users/${id}/status`, { status })
}

/** 重置账号密码（password 为空时使用默认密码） */
export function resetAdminUserPassword(id, password) {
  return request.put(`/admin/users/${id}/reset-password`, { password })
}

/** 角色列表 */
export function listRoles() {
  return request.get('/admin/roles')
}

/** 全部菜单树 */
export function listMenus() {
  return request.get('/admin/menus')
}

/** 查询角色已分配菜单 */
export function getRoleMenus(roleId) {
  return request.get(`/admin/roles/${roleId}/menus`)
}

/** 分配角色菜单（menuIds 数组） */
export function assignRoleMenus(roleId, menuIds) {
  return request.put(`/admin/roles/${roleId}/menus`, { menuIds })
}

/** 公告分页（type、status、page、size） */
export function listAdminNotices(params) {
  return request.get('/admin/notices', { params })
}

/** 新增公告 */
export function createAdminNotice(data) {
  return request.post('/admin/notices', data)
}

/** 修改公告 */
export function updateAdminNotice(id, data) {
  return request.put(`/admin/notices/${id}`, data)
}

/** 发布公告 */
export function publishAdminNotice(id) {
  return request.put(`/admin/notices/${id}/publish`)
}

/** 删除公告 */
export function deleteAdminNotice(id) {
  return request.delete(`/admin/notices/${id}`)
}

/** 系统参数列表 */
export function listConfigs() {
  return request.get('/admin/configs')
}

/** 批量新增或修改系统参数（[{ configKey, configValue }]） */
export function saveConfigs(items) {
  return request.put('/admin/configs', items)
}

/** 操作日志分页（username、module、startDate、endDate、page、size） */
export function listOperationLogs(params) {
  return request.get('/admin/logs', { params })
}

/** 总览指标 */
export function getStatsOverview() {
  return request.get('/admin/stats/overview')
}

/** 问答量趋势（type、startDate、endDate） */
export function getStatsTrend(params) {
  return request.get('/admin/stats/trend', { params })
}

/** 热门问题 Top10 */
export function getHotQuestions(limit = 10) {
  return request.get('/admin/stats/hot-questions', { params: { limit } })
}

/** 热点政策 Top10 */
export function getHotPolicies(limit = 10) {
  return request.get('/admin/stats/hot-policies', { params: { limit } })
}

/** AI 模型配置（key 为完整配置键，value 均为字符串） */
export function getAiConfig() {
  return request.get('/admin/ai/config')
}

/** 保存 AI 模型配置（Map<String,String>） */
export function saveAiConfig(data) {
  return request.put('/admin/ai/config', data)
}

/** 候选模型列表（provider：local | vendor） */
export function listAiModels(provider) {
  return request.get('/admin/ai/models', { params: { provider } })
}

/** 测试对话模型 / Embedding / Chroma 连通性 */
export function testAiConnection() {
  return request.post('/admin/ai/test')
}

/** 当前 AI 运行状态 */
export function getAiStatus() {
  return request.get('/admin/ai/status')
}
