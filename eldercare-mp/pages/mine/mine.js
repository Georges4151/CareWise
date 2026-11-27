const api = require('../../api/index')
const { ensureElderly } = require('../../utils/auth')
const { getUser, clearAuth } = require('../../utils/request')
const { getBaseUrl, setBaseUrl, DEFAULT_BASE_URL } = require('../../utils/config')
const util = require('../../utils/util')
const region = require('../../data/region')

const GENDERS = ['未填写', '男', '女']
const CARE_TYPES = ['独居', '与配偶同住', '与子女同住', '养老机构']
const PROVINCES = Object.keys(region)

Page({
  data: {
    user: {},
    avatarText: '老',
    profile: {},
    genderText: '',
    careTypeText: '',
    phoneText: '',
    unread: 0,
    genders: GENDERS,
    careTypes: CARE_TYPES,
    showProfile: false,
    form: {},
    genderIndex: 0,
    careIndex: 0,
    provinceList: PROVINCES,
    cityList: [],
    districtList: [],
    provinceIndex: -1,
    cityIndex: -1,
    districtIndex: -1,
    showPwd: false,
    pwd: { oldPassword: '', newPassword: '' },
    showBase: false,
    baseInput: '',
    saving: false
  },

  onShow() {
    if (!ensureElderly()) {
      return
    }
    const user = getUser() || {}
    this.setData({ user, avatarText: user.realName ? user.realName.charAt(0) : '老' })
    this.loadProfile()
    api.getUnreadCount().then((count) => this.setData({ unread: Number(count) || 0 })).catch(() => {})
  },

  async loadProfile() {
    try {
      const res = await api.getProfileMe()
      const user = (res && res.user) || getUser() || {}
      const profile = (res && res.profile) || {}
      this.setData({
        user,
        profile,
        genderText: util.genderText(profile.gender),
        careTypeText: util.careTypeText(profile.careType),
        phoneText: util.maskPhone(user.phone || (getUser() && getUser().phone))
      })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  go(e) {
    const url = e.currentTarget.dataset.url
    const tab = e.currentTarget.dataset.tab
    const mode = e.currentTarget.dataset.mode
    if (mode) {
      const app = getApp()
      if (app && app.globalData) {
        app.globalData.policyMode = mode
      }
    }
    if (tab) {
      wx.switchTab({ url })
      return
    }
    wx.navigateTo({ url })
  },

  openProfile() {
    const profile = this.data.profile
    const user = this.data.user
    // 按已有省市区字符串定位联动索引，定位不到按未选择处理
    const provinceIndex = PROVINCES.indexOf(profile.province || '')
    const cityList = provinceIndex > -1 ? Object.keys(region[PROVINCES[provinceIndex]]) : []
    const cityIndex = cityList.indexOf(profile.city || '')
    const districtList = cityIndex > -1 ? region[PROVINCES[provinceIndex]][cityList[cityIndex]] : []
    const districtIndex = districtList.indexOf(profile.district || '')
    this.setData({
      showProfile: true,
      genderIndex: Number(profile.gender) || 0,
      careIndex: profile.careType ? Number(profile.careType) - 1 : 0,
      cityList,
      districtList,
      provinceIndex,
      cityIndex,
      districtIndex,
      form: {
        realName: user.realName || '',
        phone: user.phone || '',
        age: profile.age ? String(profile.age) : '',
        gender: Number(profile.gender) || 0,
        careType: Number(profile.careType) || 1,
        province: profile.province || '',
        city: profile.city || '',
        district: profile.district || '',
        address: profile.address || '',
        emergencyContact: profile.emergencyContact || '',
        emergencyPhone: profile.emergencyPhone || ''
      }
    })
  },

  closeProfile() {
    this.setData({ showProfile: false })
  },

  onFormField(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ ['form.' + field]: e.detail.value })
  },

  onGender(e) {
    const index = Number(e.detail.value)
    this.setData({ genderIndex: index, 'form.gender': index })
  },

  onCareType(e) {
    const index = Number(e.detail.value)
    this.setData({ careIndex: index, 'form.careType': index + 1 })
  },

  onProvince(e) {
    const index = Number(e.detail.value)
    const province = PROVINCES[index]
    this.setData({
      provinceIndex: index,
      // 切换省份后重置市与区县
      cityList: Object.keys(region[province]),
      cityIndex: -1,
      districtList: [],
      districtIndex: -1,
      'form.province': province,
      'form.city': '',
      'form.district': ''
    })
  },

  onCity(e) {
    const index = Number(e.detail.value)
    const province = PROVINCES[this.data.provinceIndex]
    const city = this.data.cityList[index]
    this.setData({
      cityIndex: index,
      // 切换城市后重置区县
      districtList: (region[province] && region[province][city]) || [],
      districtIndex: -1,
      'form.city': city || '',
      'form.district': ''
    })
  },

  onDistrict(e) {
    const index = Number(e.detail.value)
    const district = this.data.districtList[index] || ''
    this.setData({ districtIndex: index, 'form.district': district })
  },

  async saveProfile() {
    if (this.data.saving) {
      return
    }
    const form = this.data.form
    if (form.phone && !/^1\d{10}$/.test(form.phone)) {
      wx.showToast({ title: '手机号格式不正确', icon: 'none' })
      return
    }
    const payload = {
      realName: form.realName,
      phone: form.phone,
      age: form.age ? Number(form.age) : null,
      gender: form.gender,
      careType: form.careType,
      province: form.province,
      city: form.city,
      district: form.district,
      address: form.address,
      emergencyContact: form.emergencyContact,
      emergencyPhone: form.emergencyPhone
    }
    this.setData({ saving: true })
    try {
      await api.updateProfileMe(payload)
      wx.showToast({ title: '已保存', icon: 'success' })
      this.setData({ showProfile: false })
      this.loadProfile()
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ saving: false })
    }
  },

  openPwd() {
    this.setData({ showPwd: true, pwd: { oldPassword: '', newPassword: '' } })
  },

  closePwd() {
    this.setData({ showPwd: false })
  },

  onPwdField(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ ['pwd.' + field]: e.detail.value })
  },

  async savePwd() {
    const pwd = this.data.pwd
    if (!pwd.oldPassword || !pwd.newPassword) {
      wx.showToast({ title: '请填写完整密码', icon: 'none' })
      return
    }
    if (pwd.newPassword.length < 6) {
      wx.showToast({ title: '新密码至少 6 位', icon: 'none' })
      return
    }
    try {
      await api.changePassword(pwd)
      wx.showToast({ title: '密码已修改', icon: 'success' })
      this.setData({ showPwd: false })
    } catch (e) {
      /* 错误提示已统一处理 */
    }
  },

  openBase() {
    this.setData({ showBase: true, baseInput: getBaseUrl() })
  },

  closeBase() {
    this.setData({ showBase: false })
  },

  onBaseInput(e) {
    this.setData({ baseInput: e.detail.value })
  },

  saveBase() {
    const input = (this.data.baseInput || '').trim()
    if (input && !/^https?:\/\//.test(input)) {
      wx.showToast({ title: '请填写 http:// 开头的地址', icon: 'none' })
      return
    }
    setBaseUrl(input)
    this.setData({ showBase: false })
    wx.showToast({ title: '已保存，重新登录后生效', icon: 'none' })
  },

  resetBase() {
    this.setData({ baseInput: DEFAULT_BASE_URL })
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出当前账号吗？',
      success: async (res) => {
        if (!res.confirm) {
          return
        }
        try {
          await api.logout()
        } catch (e) {
          /* 退出失败也清理本地登录态 */
        }
        clearAuth()
        wx.reLaunch({ url: '/pages/login/login' })
      }
    })
  },

  noop() {}
})
