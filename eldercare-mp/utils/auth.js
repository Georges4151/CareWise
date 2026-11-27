const { getToken, getUser } = require('./request')

/** 校验登录态，未登录时跳转登录页 */
function ensureLogin() {
  if (getToken()) {
    return true
  }
  wx.reLaunch({ url: '/pages/login/login' })
  return false
}

/** 校验登录态并要求角色为老人 */
function ensureElderly() {
  if (!ensureLogin()) {
    return false
  }
  const user = getUser()
  if (user && user.roleCode && user.roleCode !== 'ELDERLY') {
    wx.showToast({ title: '当前账号不是老人账号', icon: 'none' })
    return false
  }
  return true
}

module.exports = {
  ensureLogin,
  ensureElderly
}
