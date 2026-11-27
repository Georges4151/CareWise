const api = require('../../api/index')
const { ensureElderly } = require('../../utils/auth')
const util = require('../../utils/util')

Page({
  data: {
    mode: 'list',
    categories: [],
    activeCategory: 0,
    keyword: '',
    list: [],
    page: 1,
    size: 10,
    total: 0,
    loading: false
  },

  onLoad() {
    this.loadCategories()
  },

  onShow() {
    if (!ensureElderly()) {
      return
    }
    const app = getApp()
    const preset = app && app.globalData ? app.globalData.policyMode : ''
    if (preset) {
      app.globalData.policyMode = ''
      this.setData({ mode: preset, list: [], page: 1, total: 0 })
      this.loaded = true
      this.reload()
      return
    }
    if (!this.loaded) {
      this.loaded = true
      this.reload()
    }
  },

  onPullDownRefresh() {
    this.reload().finally(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.list.length < this.data.total && !this.data.loading) {
      this.loadPage(this.data.page + 1)
    }
  },

  async loadCategories() {
    try {
      const tree = await api.listPolicyCategories()
      const options = [{ id: 0, name: '全部' }]
      ;(tree || []).forEach((item) => {
        options.push({ id: item.id, name: item.name })
      })
      this.setData({ categories: options })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  switchMode(e) {
    const mode = e.currentTarget.dataset.mode
    if (mode === this.data.mode) {
      return
    }
    this.setData({ mode, list: [], page: 1, total: 0 })
    this.reload()
  },

  selectCategory(e) {
    const id = Number(e.currentTarget.dataset.id)
    if (id === this.data.activeCategory) {
      return
    }
    this.setData({ activeCategory: id })
    this.reload()
  },

  onKeyword(e) {
    this.setData({ keyword: e.detail.value })
  },

  search() {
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
      const mode = this.data.mode
      let res = null
      if (mode === 'favorites') {
        res = await api.listFavoritePolicies({ page, size: this.data.size })
      } else if (mode === 'history') {
        res = await api.listPolicyHistory({ page, size: this.data.size })
      } else {
        const params = { page, size: this.data.size }
        if (this.data.activeCategory) {
          params.categoryId = this.data.activeCategory
        }
        const keyword = (this.data.keyword || '').trim()
        if (keyword) {
          params.keyword = keyword
        }
        res = await api.listPolicies(params)
      }
      const records = (res && res.records) || []
      const mapped = records.map((item) => ({
        id: item.id || item.policyId,
        title: item.title,
        summary: item.summary || '',
        org: item.publishOrg || '官方发布',
        date: item.publishDate || '',
        province: item.province || '',
        timeText: util.formatTime(item.favoriteTime || item.readTime)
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

  openPolicy(e) {
    wx.navigateTo({ url: '/pages/policy/detail?id=' + e.currentTarget.dataset.id })
  },

  clearHistory() {
    wx.showModal({
      title: '清空浏览记录',
      content: '确定要清空全部浏览记录吗？',
      success: async (res) => {
        if (!res.confirm) {
          return
        }
        try {
          await api.clearPolicyHistory()
          wx.showToast({ title: '已清空', icon: 'success' })
          this.reload()
        } catch (e) {
          /* 错误提示已统一处理 */
        }
      }
    })
  }
})
