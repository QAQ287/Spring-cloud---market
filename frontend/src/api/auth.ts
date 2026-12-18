import request from '@/utils/request'

// 登录
export function login(data: { username: string; password: string }) {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}

// 获取图形验证码
export function getCaptcha() {
  return request({
    url: '/auth/captcha',
    method: 'get'
  })
}

// 注册
export function register(data: {
  username: string
  password: string
  confirmPassword: string
  phone?: string
  nickname?: string
  captchaKey: string
  captchaCode: string
}) {
  return request({
    url: '/auth/register',
    method: 'post',
    data
  })
}

// 发送短信验证码（用于短信登录/绑定手机号）
export function sendSmsCode(phone: string) {
  return request({
    url: '/auth/sms/send',
    method: 'post',
    params: { phone }
  })
}

// 重置密码
export function resetPassword(data: {
  username: string
  captchaKey: string
  captchaCode: string
  newPassword: string
  confirmPassword: string
}) {
  return request({
    url: '/auth/password/reset',
    method: 'post',
    data
  })
}

// 退出登录
export function logout() {
  return request({
    url: '/auth/logout',
    method: 'post'
  })
}

export function logoutAllDevices() {
  return request({
    url: '/auth/logout/all',
    method: 'post'
  })
}

export function cancelAccount() {
  return request({
    url: '/auth/account/cancel',
    method: 'post'
  })
}
