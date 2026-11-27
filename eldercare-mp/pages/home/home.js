const api = require('../../api/index')
const { getUser } = require('../../utils/request')
const { ensureElderly } = require('../../utils/auth')

Page({
  data: {
    user: {},
    keyword: '',
    hotQuestions: [],
    latestPolicies: [],
    unread: 0
  },

  onShow() {
    if (!ensureElderly()) {
      return
    }
    this.setData({ user: getUser() || {} })
    this.loadData()
  },

  onPullDownRefresh() {
    this.loadData().finally(() => wx.stopPullDownRefresh())
  },

  async loadData() {
    const tasks = [
      api.listHotQuestions(6).then((list) => this.setData({ hotQuestions: list || [] })).catch(() => {}),
      api.listLatestPolicies(5).then((list) => this.setData({ latestPolicies: list || [] })).catch(() => {}),
      api.getUnreadCount().then((count) => this.setData({ unread: Number(count) || 0 })).catch(() => {})
    ]
    return Promise.all(tasks)
  },

  onKeyword(e) {
    this.setData({ keyword: e.detail.value })
  },

  ask() {
    const question = (this.data.keyword || '').trim()
    if (question) {
      this.goChat(question)
      this.setData({ keyword: '' })
      return
    }
    wx.navigateTo({ url: '/pages/chat/chat' })
  },

  askHot(e) {
    this.goChat(e.currentTarget.dataset.question)
  },

  goChat(question) {
    wx.navigateTo({ url: '/pages/chat/chat?question=' + encodeURIComponent(question) })
  },

  go(e) {
    const url = e.currentTarget.dataset.url
    if (url === '/pages/policy/list') {
      wx.switchTab({ url })
      return
    }
    wx.navigateTo({ url })
  },

  goPolicyTab() {
    wx.switchTab({ url: '/pages/policy/list' })
  },

  openPolicy(e) {
    wx.navigateTo({ url: '/pages/policy/detail?id=' + e.currentTarget.dataset.id })
  },

  goNotice() {
    wx.navigateTo({ url: '/pages/notice/notice' })
  }
})
