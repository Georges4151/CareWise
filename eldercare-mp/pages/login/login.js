const api = require('../../api/index')
const { getToken, setAuth } = require('../../utils/request')

Page({
  data: {
    username: '',
    password: '',
    loading: false
  },

  onLoad() {
    if (getToken()) {
      wx.switchTab({ url: '/pages/home/home' })
    }
  },

  onUsername(e) {
    this.setData({ username: e.detail.value })
  },

  onPassword(e) {
    this.setData({ password: e.detail.value })
  },

  fillDemo() {
    this.setData({ username: '13800000001', password: '123456' })
  },

  goRegister() {
    wx.navigateTo({ url: '/pages/register/register' })
  },

  async handleLogin() {
    const { username, password, loading } = this.data
    if (loading) {
      return
    }
    if (!username.trim()) {
      wx.showToast({ title: '请输入手机号或账号', icon: 'none' })
      return
    }
    if (!password) {
      wx.showToast({ title: '请输入密码', icon: 'none' })
      return
    }
    this.setData({ loading: true })
    try {
      const data = await api.login({ username: username.trim(), password })
      setAuth(data.token, data.user)
      wx.showToast({ title: '登录成功', icon: 'success' })
      setTimeout(() => {
        wx.switchTab({ url: '/pages/home/home' })
      }, 500)
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ loading: false })
    }
  }
})
