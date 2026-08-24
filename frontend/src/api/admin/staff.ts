import request from '@/utils/request'

/** 员工信息 */
export interface StaffVO {
  id: number
  name: string
  phone: string
  username: string
  status: number       // 0禁用 1正常 2待激活
  roleKey: string
  roleName: string
  createTime?: string
  activationToken?: string
  activationExpireTime?: string
}

/** 创建员工参数 */
export interface CreateStaffDTO {
  name: string
  phone: string
  roleId: number
  roleKey: string
}

/** 获取员工列表 */
export function getStaffList(params: { page: number; size: number; keyword?: string }) {
  return request({
    url: '/admin/staff/list',
    method: 'get',
    params
  })
}

/** 创建员工（返回激活信息） */
export function createStaff(data: CreateStaffDTO) {
  return request({
    url: '/admin/staff/create',
    method: 'post',
    data
  })
}

/** 禁用/启用员工 */
export function updateStaffStatus(userId: number, status: number) {
  return request({
    url: `/admin/staff/status/${userId}`,
    method: 'put',
    params: { status }
  })
}

/** 重置激活链接 */
export function resetActivation(userId: number) {
  return request({
    url: `/admin/staff/reset-activation/${userId}`,
    method: 'put'
  })
}

/** 激活员工账号（公开接口，Token+手机号验证） */
export function activateStaff(token: string, phone: string, password: string) {
  return request({
    url: '/auth/staff/activate',
    method: 'post',
    data: { token, phone, password }
  })
}
