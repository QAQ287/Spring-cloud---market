import request from '@/utils/request'

// 商家违规接口类型
export interface StoreViolation {
  id?: number
  storeId: number
  violationType: string
  description: string
  evidence?: string
  severity: number
  penalty?: string
  status?: number
  handler?: string
  handleTime?: string
  createTime?: string
}

// 用户违规接口类型
export interface UserViolation {
  id?: number
  userId: number
  username: string
  violationType: string
  description: string
  evidence?: string
  severity: number
  penalty?: string
  penaltyAction?: number
  penaltyDuration?: number
  penaltyEndTime?: string
  status?: number
  handler?: string
  handleTime?: string
  createTime?: string
}

// 获取商家违规列表
export function getStoreViolations(params: { page: number; size: number; keyword?: string }) {
  return request({
    url: '/admin/violation/store/list',
    method: 'get',
    params
  })
}

// 创建商家违规记录
export function createStoreViolation(data: StoreViolation) {
  return request({
    url: '/admin/violation/store',
    method: 'post',
    data
  })
}

// 处理商家违规
export function handleStoreViolation(id: number, penalty: string, handler: string, duration?: number) {
  return request({
    url: `/admin/violation/store/handle/${id}`,
    method: 'post',
    params: { penalty, handler, duration }
  })
}

// 撤销商家违规处罚
export function revokeStoreViolation(id: number, handler: string) {
  return request({
    url: `/admin/violation/store/revoke/${id}`,
    method: 'post',
    params: { handler }
  })
}

// 获取用户违规列表
export function getUserViolations(params: { page: number; size: number; keyword?: string }) {
  return request({
    url: '/admin/violation/user/list',
    method: 'get',
    params
  })
}

// 创建用户违规记录
export function createUserViolation(data: UserViolation) {
  return request({
    url: '/admin/violation/user',
    method: 'post',
    data
  })
}

// 处理用户违规
export function handleUserViolation(id: number, penaltyAction: number, penalty: string, handler: string, duration?: number) {
  return request({
    url: `/admin/violation/user/handle/${id}`,
    method: 'post',
    params: { penaltyAction, penalty, handler, duration }
  })
}

// 撤销用户违规处罚
export function revokeUserViolation(id: number, handler: string) {
  return request({
    url: `/admin/violation/user/revoke/${id}`,
    method: 'post',
    params: { handler }
  })
}
