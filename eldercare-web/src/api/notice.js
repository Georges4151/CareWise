import request from '@/utils/request'

/** 我的公告分页（type：1政策更新 2客服回复 3系统公告） */
export function listNotices(params) {
  return request.get('/notice/list', { params })
}

/** 未读公告数 */
export function getUnreadCount() {
  return request.get('/notice/unread-count')
}

/** 标记单条公告已读 */
export function markNoticeRead(id) {
  return request.put(`/notice/${id}/read`)
}

/** 全部公告标记已读 */
export function markAllNoticesRead() {
  return request.put('/notice/read-all')
}
