import request from '@/utils/request'

// 获取用户画像概览
export function getUserProfileOverview() {
  return request({
    url: '/admin/analysis/user/profile/overview',
    method: 'get'
  })
}

// 获取用户画像列表
export function getUserProfileList(params: { page: number; size: number }) {
  return request({
    url: '/admin/analysis/user/profile/list',
    method: 'get',
    params
  })
}

// 获取流量概览
export function getTrafficOverview(startDate: string, endDate: string) {
  return request({
    url: '/admin/analysis/traffic/overview',
    method: 'get',
    params: { startDate, endDate }
  })
}

// 获取流量渠道分析
export function getTrafficChannel(startDate: string, endDate: string) {
  return request({
    url: '/admin/analysis/traffic/channel',
    method: 'get',
    params: { startDate, endDate }
  })
}

// 获取营销概览
export function getMarketingOverview(startTime?: string, endTime?: string) {
  return request({
    url: '/admin/analysis/marketing/overview',
    method: 'get',
    params: { startTime, endTime }
  })
}

// 获取营销ROI
export function getMarketingRoi(limit?: number) {
  return request({
    url: '/admin/analysis/marketing/roi',
    method: 'get',
    params: { limit }
  })
}
