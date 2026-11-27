const DEFAULT_BASE_URL = 'http://127.0.0.1:8080'
const BASE_URL_KEY = 'mp_base_url'

function getBaseUrl() {
  return wx.getStorageSync(BASE_URL_KEY) || DEFAULT_BASE_URL
}

function setBaseUrl(url) {
  const value = (url || '').trim().replace(/\/+$/, '')
  if (value) {
    wx.setStorageSync(BASE_URL_KEY, value)
  } else {
    wx.removeStorageSync(BASE_URL_KEY)
  }
}

function getWsUrl(token) {
  const base = getBaseUrl().replace(/^https:/, 'wss:').replace(/^http:/, 'ws:')
  return base + '/ws?token=' + encodeURIComponent(token || '')
}

module.exports = {
  DEFAULT_BASE_URL,
  getBaseUrl,
  setBaseUrl,
  getWsUrl
}
