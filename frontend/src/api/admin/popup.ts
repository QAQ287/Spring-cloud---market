import request from '@/utils/request'

// 弹窗接口类型
export interface SysPopup {
  id?: number
  title: string
  imageUrl: string
  linkUrl?: string
  position: string        // home/product/cart/profile/payment
  frequency?: string       // once/daily/always
  targetAudience?: string  // JSON: {"userLevels":[],"tags":[],"regions":[]}
  closeable?: number       // 0不可关闭 1可关闭
  status: number
  sort: number
  startTime?: string
  endTime?: string
  createTime?: string
}

// 获取弹窗列表
export function getPopupList() {
  return request<SysPopup[]>({
    url: '/admin/popup/list',
    method: 'get'
  })
}

// 获取当前有效弹窗（C端使用）
export function getActivePopups(position?: string) {
  return request<SysPopup[]>({
    url: '/admin/popup/active',
    method: 'get',
    params: position ? { position } : undefined
  })
}

// 根据ID获取弹窗
export function getPopupById(id: number) {
  return request<SysPopup>({
    url: `/admin/popup/${id}`,
    method: 'get'
  })
}

// 创建弹窗
export function createPopup(data: SysPopup) {
  return request({
    url: '/admin/popup',
    method: 'post',
    data
  })
}

// 更新弹窗
export function updatePopup(data: SysPopup) {
  return request({
    url: '/admin/popup',
    method: 'put',
    data
  })
}

// 删除弹窗
export function deletePopup(id: number) {
  return request({
    url: `/admin/popup/${id}`,
    method: 'delete'
  })
}

// 更新弹窗状态
export function updatePopupStatus(id: number, status: number) {
  return request({
    url: `/admin/popup/${id}/status`,
    method: 'put',
    params: { status }
  })
}
