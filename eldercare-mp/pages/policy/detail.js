const api = require('../../api/index')
const { ensureElderly } = require('../../utils/auth')

Page({
  data: {
    id: null,
    detail: null,
    favorite: false,
    loading: true
  },

  onLoad(options) {
    if (!ensureElderly()) {
      return
    }
    const id = Number(options.id)
    if (!id) {
      wx.showToast({ title: '政策不存在', icon: 'none' })
      return
    }
    this.setData({ id })
    this.loadDetail()
    this.checkFavorite()
  },

  async loadDetail() {
    try {
      const detail = await api.getPolicyDetail(this.data.id)
      this.setData({ detail, loading: false })
    } catch (e) {
      this.setData({ loading: false })
    }
  },

  async checkFavorite() {
    try {
      const res = await api.listFavoritePolicies({ page: 1, size: 100 })
      const records = (res && res.records) || []
      const favorite = records.some((item) => Number(item.policyId) === this.data.id)
      this.setData({ favorite })
    } catch (e) {
      /* 忽略 */
    }
  },

  async toggleFavorite() {
    try {
      if (this.data.favorite) {
        await api.unfavoritePolicy(this.data.id)
        this.setData({ favorite: false })
        wx.showToast({ title: '已取消收藏', icon: 'none' })
      } else {
        await api.favoritePolicy(this.data.id)
        this.setData({ favorite: true })
        wx.showToast({ title: '已收藏', icon: 'success' })
      }
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  askAbout() {
    const detail = this.data.detail
    if (!detail) {
      return
    }
    const question = '请用大白话讲讲《' + detail.title + '》，对我这样的老人有什么用？'
    wx.navigateTo({ url: '/pages/chat/chat?question=' + encodeURIComponent(question) })
  },

  copySource() {
    const url = this.data.detail && this.data.detail.sourceUrl
    if (!url) {
      return
    }
    wx.setClipboardData({ data: url })
  }
})
