const api = require('../../../api/index')
const { getUser } = require('../../../utils/request')
const region = require('../../../data/region')

// 性别、居住情况与档案取值保持一致
const GENDERS = ['未填写', '男', '女']
const CARE_TYPES = ['独居', '与配偶同住', '与子女同住', '养老机构']

// 常见慢病与过敏原，作为快捷标签
const CHRONIC_PRESETS = ['高血压', '糖尿病', '冠心病', '高血脂', '脑卒中', '慢性支气管炎', '关节炎', '骨质疏松']
const ALLERGY_PRESETS = ['花生', '海鲜', '青霉素', '磺胺类药物', '花粉', '鸡蛋', '牛奶']

// 标签类型：1 慢病 2 过敏
const TAG_TYPE_CHRONIC = 1
const TAG_TYPE_ALLERGY = 2

const PROVINCES = Object.keys(region)

// 合并常见标签与已选标签
function buildOptions(presets, selected) {
  const names = presets.slice()
  selected.forEach((name) => {
    if (names.indexOf(name) === -1) {
      names.push(name)
    }
  })
  return names.map((name) => ({ name, on: selected.indexOf(name) > -1 }))
}

Page({
  data: {
    age: '',
    genders: GENDERS,
    genderIndex: 0,
    careTypes: CARE_TYPES,
    careIndex: -1,
    provinces: PROVINCES,
    cities: [],
    districts: [],
    provinceIndex: -1,
    cityIndex: -1,
    districtIndex: -1,
    address: '',
    emergencyContact: '',
    emergencyPhone: '',
    chronicOptions: buildOptions(CHRONIC_PRESETS, []),
    allergyOptions: buildOptions(ALLERGY_PRESETS, []),
    chronicInput: '',
    allergyInput: '',
    saving: false
  },

  onLoad() {
    // 已存在的标签，保存时无需重复创建
    this.existingChronic = {}
    this.existingAllergy = {}
    this.loadProfile()
    this.loadTags()
  },

  /* -------------------- 数据回填 -------------------- */

  async loadProfile() {
    try {
      const res = await api.getProfileMe()
      const profile = (res && res.profile) || {}
      // 按已有省市区定位索引，定位不到按未选择处理
      const provinceIndex = PROVINCES.indexOf(profile.province || '')
      const cities = provinceIndex > -1 ? Object.keys(region[PROVINCES[provinceIndex]]) : []
      const cityIndex = cities.indexOf(profile.city || '')
      const districts = cityIndex > -1 ? region[PROVINCES[provinceIndex]][cities[cityIndex]] : []
      const districtIndex = districts.indexOf(profile.district || '')
      this.setData({
        age: profile.age ? String(profile.age) : '',
        genderIndex: Number(profile.gender) || 0,
        careIndex: profile.careType ? Number(profile.careType) - 1 : -1,
        cities,
        districts,
        provinceIndex,
        cityIndex,
        districtIndex,
        address: profile.address || '',
        emergencyContact: profile.emergencyContact || '',
        emergencyPhone: profile.emergencyPhone || ''
      })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  async loadTags() {
    let tags = []
    try {
      const res = await api.listTags()
      tags = Array.isArray(res) ? res : ((res && res.records) || [])
    } catch (e) {
      tags = []
    }
    const chronicSelected = []
    const allergySelected = []
    tags.forEach((tag) => {
      const value = (tag && tag.tagValue) || ''
      if (!value) {
        return
      }
      if (Number(tag.tagType) === TAG_TYPE_CHRONIC) {
        chronicSelected.push(value)
        this.existingChronic[value] = true
      } else if (Number(tag.tagType) === TAG_TYPE_ALLERGY) {
        allergySelected.push(value)
        this.existingAllergy[value] = true
      }
    })
    // 保留用户已经手动选中的标签
    this.data.chronicOptions.forEach((item) => {
      if (item.on && chronicSelected.indexOf(item.name) === -1) {
        chronicSelected.push(item.name)
      }
    })
    this.data.allergyOptions.forEach((item) => {
      if (item.on && allergySelected.indexOf(item.name) === -1) {
        allergySelected.push(item.name)
      }
    })
    this.setData({
      chronicOptions: buildOptions(CHRONIC_PRESETS, chronicSelected),
      allergyOptions: buildOptions(ALLERGY_PRESETS, allergySelected)
    })
  },

  /* -------------------- 表单输入 -------------------- */

  onAge(e) {
    this.setData({ age: e.detail.value })
  },

  onGender(e) {
    this.setData({ genderIndex: Number(e.detail.value) })
  },

  onCareType(e) {
    this.setData({ careIndex: Number(e.detail.value) })
  },

  onProvince(e) {
    const index = Number(e.detail.value)
    this.setData({
      provinceIndex: index,
      // 切换省份后重置市与区县
      cities: Object.keys(region[PROVINCES[index]]),
      cityIndex: -1,
      districts: [],
      districtIndex: -1
    })
  },

  onCity(e) {
    const index = Number(e.detail.value)
    const province = PROVINCES[this.data.provinceIndex]
    const city = this.data.cities[index]
    this.setData({
      cityIndex: index,
      // 切换城市后重置区县
      districts: region[province][city] || [],
      districtIndex: -1
    })
  },

  onDistrict(e) {
    this.setData({ districtIndex: Number(e.detail.value) })
  },

  onAddress(e) {
    this.setData({ address: e.detail.value })
  },

  onEmergencyContact(e) {
    this.setData({ emergencyContact: e.detail.value })
  },

  onEmergencyPhone(e) {
    this.setData({ emergencyPhone: e.detail.value })
  },

  /* -------------------- 标签选择 -------------------- */

  toggleTag(e) {
    const type = e.currentTarget.dataset.type
    const index = Number(e.currentTarget.dataset.index)
    const key = type === 'chronic' ? 'chronicOptions' : 'allergyOptions'
    const options = this.data[key]
    if (!options[index]) {
      return
    }
    this.setData({ [key + '[' + index + '].on']: !options[index].on })
  },

  onCustomInput(e) {
    const type = e.currentTarget.dataset.type
    this.setData({ [type === 'chronic' ? 'chronicInput' : 'allergyInput']: e.detail.value })
  },

  addCustom(e) {
    const type = e.currentTarget.dataset.type
    const optionKey = type === 'chronic' ? 'chronicOptions' : 'allergyOptions'
    const name = (this.data[type === 'chronic' ? 'chronicInput' : 'allergyInput'] || '').trim()
    if (!name) {
      wx.showToast({ title: '请输入标签内容', icon: 'none' })
      return
    }
    const options = this.data[optionKey].slice()
    const index = options.findIndex((item) => item.name === name)
    if (index > -1) {
      this.setData({ [optionKey + '[' + index + '].on']: true })
    } else {
      options.push({ name, on: true })
      this.setData({ [optionKey]: options })
    }
    this.setData({ [type === 'chronic' ? 'chronicInput' : 'allergyInput']: '' })
  },

  /* -------------------- 保存与跳过 -------------------- */

  handleSkip() {
    wx.switchTab({ url: '/pages/home/home' })
  },

  async handleSave() {
    if (this.data.saving) {
      return
    }
    const user = getUser() || {}
    const phone = user.phone || ''
    // 手机号允许为空，填写时必须为 11 位
    if (phone && !/^1\d{10}$/.test(phone)) {
      wx.showToast({ title: '手机号格式不正确', icon: 'none' })
      return
    }
    const emergencyPhone = (this.data.emergencyPhone || '').trim()
    if (emergencyPhone && !/^1\d{10}$/.test(emergencyPhone)) {
      wx.showToast({ title: '紧急联系电话格式不正确', icon: 'none' })
      return
    }
    const ageText = (this.data.age || '').trim()
    if (ageText && !/^\d{1,3}$/.test(ageText)) {
      wx.showToast({ title: '请输入正确的年龄', icon: 'none' })
      return
    }
    const payload = {
      realName: user.realName || '',
      phone,
      age: ageText ? Number(ageText) : null,
      gender: this.data.genderIndex,
      careType: this.data.careIndex > -1 ? this.data.careIndex + 1 : null,
      province: this.data.provinceIndex > -1 ? PROVINCES[this.data.provinceIndex] : '',
      city: this.data.cityIndex > -1 ? this.data.cities[this.data.cityIndex] : '',
      district: this.data.districtIndex > -1 ? this.data.districts[this.data.districtIndex] : '',
      address: (this.data.address || '').trim(),
      emergencyContact: (this.data.emergencyContact || '').trim(),
      emergencyPhone
    }
    // 只创建新选中、且已有标签中不存在的标签，避免唯一键冲突
    const newTags = []
    this.data.chronicOptions.forEach((item) => {
      if (item.on && !this.existingChronic[item.name]) {
        newTags.push({ tagType: TAG_TYPE_CHRONIC, tagValue: item.name })
      }
    })
    this.data.allergyOptions.forEach((item) => {
      if (item.on && !this.existingAllergy[item.name]) {
        newTags.push({ tagType: TAG_TYPE_ALLERGY, tagValue: item.name })
      }
    })
    this.setData({ saving: true })
    try {
      await api.updateProfileMe(payload)
      for (let i = 0; i < newTags.length; i++) {
        await api.createTag(newTags[i])
      }
      wx.showToast({ title: '保存成功', icon: 'success' })
      setTimeout(() => {
        wx.switchTab({ url: '/pages/home/home' })
      }, 600)
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ saving: false })
    }
  }
})
