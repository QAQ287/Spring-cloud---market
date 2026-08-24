import request from '@/utils/request'

// 商家视图对象类型
export interface StoreVO {
  id: number
  name: string
  logo?: string
  contactName?: string
  contactPhone?: string
  status: number
  score: number
  sales: number
  productCount: number
  createTime?: string
  address?: string
  description?: string
}

// 商家入驻申请类型
export interface StoreApply {
  id: number
  storeName: string
  storeType: string
  legalName: string
  phone: string
  status: number
  rejectReason?: string
  createTime?: string
}

// 获取商家列表
export function getStoreList(params: { page: number; size: number; keyword?: string; status?: number }) {
  return request({
    url: '/store/manage/list',
    method: 'get',
    params
  })
}

// 获取商家详情
export function getStoreDetail(storeId: number) {
  return request<StoreVO>({
    url: `/store/manage/${storeId}`,
    method: 'get'
  })
}

// 更新商家状态
export function updateStoreStatus(storeId: number, status: number, reason?: string) {
  return request({
    url: `/store/manage/status/${storeId}`,
    method: 'put',
    params: { status, reason }
  })
}

// 获取待审核入驻申请
export function getPendingApplies() {
  return request<StoreApply[]>({
    url: '/store/manage/apply/pending',
    method: 'get'
  })
}

// 根据ID获取入驻申请
export function getApplyById(id: number) {
  return request<StoreApply>({
    url: `/store/manage/apply/${id}`,
    method: 'get'
  })
}

// 审核入驻申请
export function auditApply(id: number, status: number, auditor: string, reason?: string) {
  return request({
    url: `/store/manage/apply/audit/${id}`,
    method: 'post',
    params: { status, auditor, reason }
  })
}
