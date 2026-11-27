import request from '@/utils/request'

/** 当前用户基本信息 + 老人档案 + 画像标签 */
export function getProfileMe() {
  return request.get('/profile/me')
}

/** 修改基本信息与档案 */
export function updateProfileMe(data) {
  return request.put('/profile/me', data)
}

/** 体检就诊记录分页（page、size、type：1体检 2就诊 3自测） */
export function listHealthRecords(params) {
  return request.get('/profile/health-records', { params })
}

/** 新增体检就诊记录 */
export function createHealthRecord(data) {
  return request.post('/profile/health-records', data)
}

/** 修改体检就诊记录 */
export function updateHealthRecord(id, data) {
  return request.put(`/profile/health-records/${id}`, data)
}

/** 删除体检就诊记录 */
export function deleteHealthRecord(id) {
  return request.delete(`/profile/health-records/${id}`)
}

/** 用药记录分页（page、size、active） */
export function listMedications(params) {
  return request.get('/profile/medications', { params })
}

/** 新增用药记录 */
export function createMedication(data) {
  return request.post('/profile/medications', data)
}

/** 修改用药记录 */
export function updateMedication(id, data) {
  return request.put(`/profile/medications/${id}`, data)
}

/** 删除用药记录 */
export function deleteMedication(id) {
  return request.delete(`/profile/medications/${id}`)
}

/** 查询饮食偏好（allergies/taboos/tastes/nutrients） */
export function getDietPreference() {
  return request.get('/profile/diet-preference')
}

/** 保存饮食偏好（四类标签整体替换） */
export function saveDietPreference(data) {
  return request.put('/profile/diet-preference', data)
}

/** 查询画像标签（tagType：1慢病 2过敏 3忌口 4口味 5营养 6其他） */
export function listTags(params) {
  return request.get('/profile/tags', { params })
}

/** 新增画像标签 */
export function createTag(data) {
  return request.post('/profile/tags', data)
}

/** 修改画像标签 */
export function updateTag(id, data) {
  return request.put(`/profile/tags/${id}`, data)
}

/** 删除画像标签 */
export function deleteTag(id) {
  return request.delete(`/profile/tags/${id}`)
}

/** 上传图片或报告，表单字段名 file，返回 { url, name } */
export function uploadProfileFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/profile/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
