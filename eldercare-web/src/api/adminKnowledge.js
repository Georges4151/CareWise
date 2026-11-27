import request from '@/utils/request'

/** 知识分类树 */
export function listKnowledgeCategories() {
  return request.get('/admin/knowledge/categories')
}

/** 新增知识分类（parentId、name、sort、status） */
export function createKnowledgeCategory(data) {
  return request.post('/admin/knowledge/categories', data)
}

/** 修改知识分类 */
export function updateKnowledgeCategory(id, data) {
  return request.put(`/admin/knowledge/categories/${id}`, data)
}

/** 删除知识分类 */
export function deleteKnowledgeCategory(id) {
  return request.delete(`/admin/knowledge/categories/${id}`)
}

/** 知识条目分页（page、size、categoryId、keyword、auditStatus、status） */
export function listKnowledgeItems(params) {
  return request.get('/admin/knowledge/items', { params })
}

/** 新增知识条目 */
export function createKnowledgeItem(data) {
  return request.post('/admin/knowledge/items', data)
}

/** 修改知识条目 */
export function updateKnowledgeItem(id, data) {
  return request.put(`/admin/knowledge/items/${id}`, data)
}

/** 删除知识条目 */
export function deleteKnowledgeItem(id) {
  return request.delete(`/admin/knowledge/items/${id}`)
}

/** 审核知识条目（pass=true 通过，false 驳回） */
export function auditKnowledgeItem(id, data) {
  return request.put(`/admin/knowledge/items/${id}/audit`, data)
}

/** Excel 批量导入知识条目，表单字段名 file */
export function importKnowledgeExcel(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/admin/knowledge/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 条件导出知识条目（返回二进制流） */
export function exportKnowledge(params) {
  return request.get('/admin/knowledge/export', { params, responseType: 'blob' })
}

/** 重建向量索引 */
export function rebuildKnowledgeIndex() {
  return request.post('/admin/knowledge/rebuild-index')
}

/** 未命中问题分页（page、size、keyword） */
export function listUnknownQuestions(params) {
  return request.get('/admin/knowledge/unknown', { params })
}

/** 未命中问题转知识条目（categoryId、question、answer） */
export function convertUnknownToKnowledge(id, data) {
  return request.post(`/admin/knowledge/unknown/${id}/to-knowledge`, data)
}

/** 菜谱分页（page、size、keyword、tag） */
export function listRecipesAdmin(params) {
  return request.get('/admin/knowledge/recipes', { params })
}

/** 新增菜谱 */
export function createRecipe(data) {
  return request.post('/admin/knowledge/recipes', data)
}

/** 修改菜谱 */
export function updateRecipe(id, data) {
  return request.put(`/admin/knowledge/recipes/${id}`, data)
}

/** 删除菜谱 */
export function deleteRecipe(id) {
  return request.delete(`/admin/knowledge/recipes/${id}`)
}
