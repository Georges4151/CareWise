const api = require('../../api/index')
const { setAuth } = require('../../utils/request')

Page({
  data: {
    phone: '',
    realName: '',
    password: '',
    confirm: '',
    loading: false
  },

  onPhone(e) {
    this.setData({ phone: e.detail.value })
  },

  onRealName(e) {
    this.setData({ realName: e.detail.value })
  },

  onPassword(e) {
    this.setData({ password: e.detail.value })
  },

  onConfirm(e) {
    this.setData({ confirm: e.detail.value })
  },

  async handleRegister() {
    const { phone, realName, password, confirm, loading } = this.data
    if (loading) {
      return
    }
    if (!/^1[3-9]\d{9}$/.test(phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
      return
    }
    if (!realName.trim()) {
      wx.showToast({ title: '请填写姓名', icon: 'none' })
      return
    }
    if (!password || password.length < 6) {
      wx.showToast({ title: '密码至少 6 位', icon: 'none' })
      return
    }
    if (password !== confirm) {
      wx.showToast({ title: '两次输入的密码不一致', icon: 'none' })
      return
    }
    this.setData({ loading: true })
    try {
      await api.register({ username: phone, password, realName: realName.trim(), phone })
      const data = await api.login({ username: phone, password })
      setAuth(data.token, data.user)
      wx.showToast({ title: '注册成功', icon: 'success' })
      setTimeout(() => {
        // 注册成功后引导用户继续完善健康档案
        wx.redirectTo({ url: '/pages/register/health/health' })
      }, 500)
    } catch (e) {
      /* 错误提示已统一处理 */
    } finally {
      this.setData({ loading: false })
    }
  }
})
