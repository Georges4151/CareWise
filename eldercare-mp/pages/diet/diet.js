const api = require('../../api/index')
const { ensureElderly } = require('../../utils/auth')
const { getBaseUrl } = require('../../utils/config')
const util = require('../../utils/util')

const GROUP_DEFS = [
  { key: 'allergies', title: '过敏食物', presets: ['海鲜', '花生', '牛奶', '鸡蛋', '芒果', '小麦'] },
  { key: 'taboos', title: '忌口', presets: ['辛辣', '油腻', '生冷', '甜食', '腌制'] },
  { key: 'tastes', title: '口味偏好', presets: ['清淡', '少盐', '少油', '软烂', '偏甜'] },
  { key: 'nutrients', title: '营养需求', presets: ['高蛋白', '高钙', '补铁', '膳食纤维', '低脂'] }
]

Page({
  data: {
    groups: [],
    saving: false,
    recipes: [],
    recipeKeyword: '',
    recipePage: 1,
    recipeSize: 10,
    recipeTotal: 0,
    recipeLoading: false
  },

  onShow() {
    if (!ensureElderly()) {
      return
    }
    if (!this.loaded) {
      this.loaded = true
      this.loadPreference()
      this.reloadRecipes()
    }
  },

  onPullDownRefresh() {
    Promise.all([this.loadPreference(), this.reloadRecipes()]).finally(() => wx.stopPullDownRefresh())
  },

  onReachBottom() {
    if (this.data.recipes.length < this.data.recipeTotal && !this.data.recipeLoading) {
      this.loadRecipes(this.data.recipePage + 1)
    }
  },

  buildGroups(pref) {
    const data = pref || {}
    return GROUP_DEFS.map((def) => {
      const selected = data[def.key] || []
      const names = def.presets.slice()
      selected.forEach((name) => {
        if (names.indexOf(name) === -1) {
          names.push(name)
        }
      })
      return {
        key: def.key,
        title: def.title,
        custom: '',
        options: names.map((name) => ({ name, on: selected.indexOf(name) > -1 }))
      }
    })
  },

  async loadPreference() {
    try {
      const pref = await api.getDietPreference()
      this.setData({ groups: this.buildGroups(pref) })
    } catch (e) {
      this.setData({ groups: this.buildGroups(null) })
    }
  },

  toggleTag(e) {
    const g = Number(e.currentTarget.dataset.g)
    const t = Number(e.currentTarget.dataset.t)
    const group = this.data.groups[g]
    if (!group) {
      return
    }
    const on = !group.options[t].on
    this.setData({ ['groups[' + g + '].options[' + t + '].on']: on })
  },

  onCustom(e) {
    const g = Number(e.currentTarget.dataset.g)
    this.setData({ ['groups[' + g + '].custom']: e.detail.value })
  },

  addCustom(e) {
    const g = Number(e.currentTarget.dataset.g)
    const group = this.data.groups[g]
    const name = ((group && group.custom) || '').trim()
    if (!name) {
      wx.showToast({ title: '请输入标签内容', icon: 'none' })
      return
    }
    const options = group.options.slice()
    const index = options.findIndex((item) => item.name === name)
    if (index > -1) {
      this.setData({ ['groups[' + g + '].options[' + index + '].on']: true })
    } else {
      options.push({ name, on: true })
      this.setData({ ['groups[' + g + '].options']: options })
    }
    this.setData({ ['groups[' + g + '].custom']: '' })
  },

  async savePreference() {
    if (this.data.saving) {
      return
    }
    const payload = { allergies: [], taboos: [], tastes: [], nutrients: [] }
    this.data.groups.forEach((group) => {
      payload[group.key] = group.options.filter((item) => item.on).map((item) => item.name)
    })
    this.setData({ saving: true })
    try {
      await api.saveDietPreference(payload)
      wx.showToast({ title: '已保存', icon: 'success' })
      this.reloadRecipes()
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ saving: false })
    }
  },

  onRecipeKeyword(e) {
    this.setData({ recipeKeyword: e.detail.value })
  },

  searchRecipes() {
    this.reloadRecipes()
  },

  reloadRecipes() {
    this.setData({ recipes: [], recipePage: 1, recipeTotal: 0 })
    return this.loadRecipes(1)
  },

  async loadRecipes(page) {
    if (this.data.recipeLoading) {
      return
    }
    this.setData({ recipeLoading: true })
    try {
      const params = { page, size: this.data.recipeSize }
      const keyword = (this.data.recipeKeyword || '').trim()
      if (keyword) {
        params.keyword = keyword
      }
      const res = await api.listRecipes(params)
      const records = (res && res.records) || []
      const mapped = records.map((item) => ({
        id: item.id,
        name: item.name,
        mealText: util.mealTypeText(item.mealType),
        ingredients: item.ingredients || '',
        taboo: item.taboo || '',
        nutrition: item.nutrition || '',
        tags: (item.suitableTags || '').split(/[,，、]/).filter(Boolean),
        image: item.imageUrl ? (item.imageUrl.indexOf('http') === 0 ? item.imageUrl : getBaseUrl() + item.imageUrl) : ''
      }))
      this.setData({
        recipes: page === 1 ? mapped : this.data.recipes.concat(mapped),
        recipePage: page,
        recipeTotal: (res && res.total) || 0
      })
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ recipeLoading: false })
    }
  }
})
