import request from '@/utils/request'

// Banner接口返回类型
export interface Banner {
  id: number
  title: string
  imageUrl: string
  linkUrl: string
  position: string
  sort: number
  status: number
  startTime: string
  endTime: string
}

// 获取首页Banner列表
export function getBannerList(position?: string) {
  return request<Banner[]>({
    url: '/admin/banner/list',
    method: 'get',
    params: position ? { position } : undefined
  })
}

// 管理端：获取所有Banner
export function getAllBanners() {
  return request<Banner[]>({
    url: '/admin/banner/all',
    method: 'get'
  })
}

// 管理端：新增Banner
export function addBanner(data: Partial<Banner>) {
  return request({
    url: '/admin/banner',
    method: 'post',
    data
  })
}

// 管理端：更新Banner
export function updateBanner(data: Partial<Banner>) {
  return request({
    url: '/admin/banner',
    method: 'put',
    data
  })
}

// 管理端：删除Banner
export function deleteBanner(id: number) {
  return request({
    url: `/admin/banner/${id}`,
    method: 'delete'
  })
}

// 管理端：更新Banner状态
export function updateBannerStatus(id: number, status: number) {
  return request({
    url: `/admin/banner/${id}/status`,
    method: 'put',
    params: { status }
  })
}
