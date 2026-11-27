const api = require('../../api/index')
const { ensureElderly } = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: {
    type: 0,
    types: [
      { id: 0, name: '全部' },
      { id: 1, name: '政策更新' },
      { id: 2, name: '客服回复' },
      { id: 3, name: '系统公告' }
    ],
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

  switchType(e) {
    const type = Number(e.currentTarget.dataset.type)
    if (type === this.data.type) {
      return
    }
    this.setData({ type })
    this.reload()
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
      const params = { page, size: this.data.size }
      if (this.data.type) {
        params.type = this.data.type
      }
      const res = await api.listNotices(params)
      const records = (res && res.records) || []
      const mapped = records.map((item) => ({
        id: item.id,
        title: item.title,
        content: item.content || '',
        noticeType: item.noticeType,
        typeText: this.typeText(item.noticeType),
        read: !!item.read,
        time: util.formatTime(item.publishTime),
        open: false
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

  typeText(type) {
    const map = { 1: '政策更新', 2: '客服回复', 3: '系统公告' }
    return map[Number(type)] || '通知'
  },

  async toggle(e) {
    const index = Number(e.currentTarget.dataset.index)
    const item = this.data.list[index]
    if (!item) {
      return
    }
    const open = !item.open
    this.setData({ ['list[' + index + '].open']: open })
    if (open && !item.read) {
      try {
        await api.markNoticeRead(item.id)
        this.setData({ ['list[' + index + '].read']: true })
      } catch (err) {
        /* 错误提示已统一处理 */
      }
    }
  },

  async readAll() {
    try {
      await api.markAllNoticesRead()
      const list = this.data.list.map((item) => Object.assign({}, item, { read: true }))
      this.setData({ list })
      wx.showToast({ title: '已全部标为已读', icon: 'success' })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  }
})
