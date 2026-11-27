const { getBaseUrl } = require('./config')

const TOKEN_KEY = 'ec_token'
const USER_KEY = 'ec_user'

function getToken() {
  return wx.getStorageSync(TOKEN_KEY) || ''
}

function getUser() {
  return wx.getStorageSync(USER_KEY) || null
}

function setAuth(token, user) {
  if (token) {
    wx.setStorageSync(TOKEN_KEY, token)
  }
  if (user) {
    wx.setStorageSync(USER_KEY, user)
    const app = getApp()
    if (app && app.globalData) {
      app.globalData.userInfo = user
    }
  }
}

function clearAuth() {
  wx.removeStorageSync(TOKEN_KEY)
  wx.removeStorageSync(USER_KEY)
  const app = getApp()
  if (app && app.globalData) {
    app.globalData.userInfo = null
  }
}

let redirecting = false

function redirectToLogin() {
  clearAuth()
  if (redirecting) {
    return
  }
  redirecting = true
  wx.reLaunch({
    url: '/pages/login/login',
    complete() {
      setTimeout(() => {
        redirecting = false
      }, 600)
    }
  })
}

function buildHeader(extra) {
  const header = Object.assign({ 'Content-Type': 'application/json' }, extra || {})
  const token = getToken()
  if (token) {
    header.Authorization = 'Bearer ' + token
  }
  return header
}

function request(options) {
  const opts = options || {}
  return new Promise((resolve, reject) => {
    wx.request({
      url: getBaseUrl() + opts.url,
      method: opts.method || 'GET',
      data: opts.data || {},
      header: buildHeader(opts.header),
      timeout: opts.timeout || 20000,
      success(res) {
        if (res.statusCode === 401) {
          redirectToLogin()
          reject(new Error('登录已失效，请重新登录'))
          return
        }
        const body = res.data
        if (body && body.code === 0) {
          resolve(body.data)
          return
        }
        const code = body ? body.code : undefined
        if (code === 20001 || code === 20002) {
          redirectToLogin()
          reject(new Error('登录已失效，请重新登录'))
          return
        }
        const message = (body && body.message) || '操作失败，请稍后再试'
        if (opts.showError !== false) {
          wx.showToast({ title: message, icon: 'none' })
        }
        reject(new Error(message))
      },
      fail(err) {
        if (opts.showError !== false) {
          wx.showToast({ title: '网络不太好，稍后再试', icon: 'none' })
        }
        reject(err)
      }
    })
  })
}

function uploadFile(filePath) {
  return new Promise((resolve, reject) => {
    wx.uploadFile({
      url: getBaseUrl() + '/api/profile/upload',
      filePath,
      name: 'file',
      header: buildHeader(),
      success(res) {
        let body = null
        try {
          body = JSON.parse(res.data)
        } catch (e) {
          body = null
        }
        if (body && body.code === 0) {
          resolve(body.data)
          return
        }
        const message = (body && body.message) || '上传失败，请稍后再试'
        wx.showToast({ title: message, icon: 'none' })
        reject(new Error(message))
      },
      fail(err) {
        wx.showToast({ title: '上传失败，请检查网络', icon: 'none' })
        reject(err)
      }
    })
  })
}

module.exports = {
  TOKEN_KEY,
  USER_KEY,
  getToken,
  getUser,
  setAuth,
  clearAuth,
  redirectToLogin,
  buildHeader,
  request,
  uploadFile
}
