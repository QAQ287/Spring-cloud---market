import request from '@/utils/request'

// 用户视图对象类型
export interface UserVO {
  id: number
  username: string
  nickname?: string
  phone?: string
  email?: string
  gender: number
  status: number
  userType: number
  level: number
  points: number
  lastLoginTime?: string
  commentBanned?: number
  orderBanned?: number
  purchaseLimit?: number
  createTime?: string
}

// 用户创建数据传输对象类型
export interface UserCreateDTO {
  username: string
  password: string
  nickname?: string
  phone?: string
  email?: string
  userType?: number
}

// 获取用户列表
export function getUserList(params: { page: number; size: number; keyword?: string }) {
  return request({
    url: '/admin/user/list',
    method: 'get',
    params
  })
}

// 创建用户
export function createUser(data: UserCreateDTO) {
  return request({
    url: '/admin/user',
    method: 'post',
    data
  })
}

// 更新用户
export function updateUser(id: number, data: Partial<UserVO>) {
  return request({
    url: `/admin/user/${id}`,
    method: 'put',
    data
  })
}

// 更新用户状态
export function updateUserStatus(id: number, status: number) {
  return request({
    url: `/admin/user/status/${id}`,
    method: 'put',
    params: { status }
  })
}

// 用户处罚
export function applyPenalty(id: number, params: { commentBanned?: number; orderBanned?: number; purchaseLimit?: number }) {
  return request({
    url: `/admin/user/penalty/${id}`,
    method: 'put',
    params
  })
}
