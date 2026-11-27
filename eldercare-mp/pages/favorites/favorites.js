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
      const res = await api.listFavoriteQuestions({ page, size: this.data.size })
      const records = (res && res.records) || []
      const mapped = records.map((item) => ({
        id: item.id,
        question: item.question,
        answer: item.answer || '',
        time: util.formatTime(item.createTime)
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

  askAgain(e) {
    const question = e.currentTarget.dataset.question
    if (question) {
      wx.navigateTo({ url: '/pages/chat/chat?question=' + encodeURIComponent(question) })
    }
  },

  remove(e) {
    const id = Number(e.currentTarget.dataset.id)
    const index = Number(e.currentTarget.dataset.index)
    wx.showModal({
      title: '取消收藏',
      content: '确定不再收藏这个问题吗？',
      success: async (res) => {
        if (!res.confirm) {
          return
        }
        try {
          await api.removeFavoriteQuestion(id)
          const list = this.data.list.slice()
          list.splice(index, 1)
          this.setData({ list, total: Math.max(this.data.total - 1, 0) })
          wx.showToast({ title: '已取消收藏', icon: 'none' })
        } catch (err) {
          /* 错误提示已统一处理 */
        }
      }
    })
  }
})
