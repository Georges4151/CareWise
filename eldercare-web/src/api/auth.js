import request from '@/utils/request'

/** 账号密码登录，返回 token、有效期与用户信息 */
export function login(data) {
  return request.post('/auth/login', data)
}

/** 老人注册：username 使用手机号，另可传 realName、phone */
export function register(data) {
  return request.post('/auth/register', data)
}

/** 发送短信验证码（mock 环境直接返回 code） */
export function sendSmsCode(phone) {
  return request.post('/auth/sms-code', { phone })
}

/** 退出登录，服务端将 token 加入黑名单 */
export function logout() {
  return request.post('/auth/logout')
}

/** 修改密码（oldPassword、newPassword） */
export function changePassword(data) {
  return request.put('/auth/password', data)
}
