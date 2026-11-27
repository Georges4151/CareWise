import axios from 'axios'
import { ElMessage } from 'element-plus'

const TOKEN_KEY = 'ec_token'
const USER_KEY = 'ec_user'

const service = axios.create({
  baseURL: '/api',
  timeout: 20000
})

/** 清理登录态并跳转登录页，保留当前地址用于登录后回跳 */
function redirectToLogin() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  const current = `${window.location.pathname}${window.location.search}`
  if (!current.startsWith('/login')) {
    window.location.href = `/login?redirect=${encodeURIComponent(current)}`
  }
}

/** 请求拦截：统一携带 Bearer token */
service.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

/**
 * 响应拦截：
 * code === 0 直接返回 data；
 * 20001/20002 清理登录态并跳登录；
 * 其余业务错误统一提示 message。
 */
service.interceptors.response.use(
  (response) => {
    if (response.config && response.config.responseType === 'blob') {
      return response.data
    }
    const res = response.data
    if (res && res.code === 0) {
      return res.data
    }
    const code = res ? res.code : undefined
    if (code === 20001 || code === 20002) {
      redirectToLogin()
      return Promise.reject(new Error(res.message || '登录已失效，请重新登录'))
    }
    const message = (res && res.message) || '操作失败，请稍后再试'
    ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
  (error) => {
    const status = error.response ? error.response.status : 0
    if (status === 401) {
      redirectToLogin()
      return Promise.reject(error)
    }
    const data = error.response && error.response.data
    const message = (data && data.message) || (status === 403 ? '没有操作权限' : '网络不太好，稍后再试')
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export { TOKEN_KEY, USER_KEY }
export default service
