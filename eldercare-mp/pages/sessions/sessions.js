const api = require('../../api/index')
const { ensureElderly } = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: {
    list: [],
    page: 1,
    size: 10,
    total: 0,
    loading: false
  },

  onShow() {
    if (!ensureElderly()) {
      return
    }
    this.reload()
  },

  onPullDownRefresh() {
    this.reload().finally(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.list.length < this.data.total && !this.data.loading) {
      this.loadPage(this.data.page + 1)
    }
  },

  reload() {
    this.setData({ list: [], page: 1, total: 0 })
    return this.loadPage(1)
  },

  async loadPage(page) {
    if (this.data.loading) {
      return
    }
    this.setData({ loading: true })
    try {
      const res = await api.listSessions({ page, size: this.data.size })
      const records = (res && res.records) || []
      const mapped = records.map((item) => ({
        id: item.id,
        sessionNo: item.sessionNo,
        status: item.status,
        statusText: util.sessionStatusText(item.status),
        lastMessage: item.lastMessage || '暂无消息',
        time: util.formatTime(item.lastMessageTime || item.createTime),
        rating: item.rating
      }))
      this.setData({
        list: page === 1 ? mapped : this.data.list.concat(mapped),
        page,
        total: (res && res.total) || 0
      })
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ loading: false })
    }
  },

  openSession(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/chat/chat?sessionId=' + id })
  },

  newChat() {
    wx.navigateTo({ url: '/pages/chat/chat' })
  }
})
