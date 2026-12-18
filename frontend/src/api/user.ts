import request from '@/utils/request'

/**
 * 获取当前登录用户信息
 */
export function getUserInfo() {
  return request.get('/user/info')
}

/**
 * 更新当前用户信息（昵称、头像、性别、邮箱）
 */
export function updateUserInfo(data: {
  nickname?: string
  avatar?: string
  gender?: number
  email?: string
}) {
  return request.put('/user/info', data)
}

/**
 * 更新手机号
 */
export function updatePhone(newPhone: string, code?: string) {
  return request.put('/user/phone', null, {
    params: { newPhone, code }
  })
}

/**
 * 修改密码
 */
export function updatePassword(oldPassword: string, newPassword: string) {
  return request.put('/user/password', null, {
    params: { oldPassword, newPassword }
  })
}

export function getBalance() {
  return request.get('/user/balance')
}
