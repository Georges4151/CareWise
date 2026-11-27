import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi } from '@/api/auth'
import { getProfileMe } from '@/api/profile'
import { disconnect } from '@/utils/ws'
import { TOKEN_KEY, USER_KEY } from '@/utils/request'

function readCachedUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const userInfo = ref(readCachedUser())

  const role = computed(() => (userInfo.value && userInfo.value.roleCode) || '')
  const isLogin = computed(() => !!token.value)
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isAgent = computed(() => role.value === 'AGENT')
  const isElderly = computed(() => role.value === 'ELDERLY')
  const displayName = computed(() => {
    if (!userInfo.value) {
      return '未登录'
    }
    return userInfo.value.realName || userInfo.value.username || '用户'
  })

  function setToken(value) {
    token.value = value || ''
    if (value) {
      localStorage.setItem(TOKEN_KEY, value)
    } else {
      localStorage.removeItem(TOKEN_KEY)
    }
  }

  function setUser(value) {
    userInfo.value = value || null
    if (value) {
      localStorage.setItem(USER_KEY, JSON.stringify(value))
    } else {
      localStorage.removeItem(USER_KEY)
    }
  }

  /** 账号密码登录，保存 token 与用户信息 */
  async function login(payload) {
    const data = await loginApi(payload)
    setToken(data && data.token)
    setUser(data && data.user)
    return data
  }

  /** 拉取当前用户档案并刷新本地用户信息 */
  async function fetchMe() {
    const data = await getProfileMe()
    if (data && data.user) {
      setUser({ ...(userInfo.value || {}), ...data.user })
    }
    return data
  }

  /** 退出登录：通知后端、断开实时连接、清理本地状态 */
  async function logout() {
    try {
      if (token.value) {
        await logoutApi()
      }
    } catch (e) {
      /* 忽略退出接口异常 */
    }
    clearLoginState()
  }

  function clearLoginState() {
    disconnect()
    setToken('')
    setUser(null)
  }

  return {
    token,
    userInfo,
    role,
    isLogin,
    isAdmin,
    isAgent,
    isElderly,
    displayName,
    setToken,
    setUser,
    login,
    fetchMe,
    logout,
    clearLoginState
  }
})
