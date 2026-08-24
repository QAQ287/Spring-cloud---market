import request from '@/utils/request'

// 活动视图对象类型
export interface ActivityVO {
  id?: number
  activityType: string
  name: string
  status: string
  startTime?: string
  endTime?: string
  description?: string
}

// 获取活动列表
export function getActivityList(params: { page: number; size: number; keyword?: string; type?: string; status?: string }) {
  return request({
    url: '/admin/activity/list',
    method: 'get',
    params
  })
}

// 创建活动（运营端直接下发）
export function createActivity(data: Record<string, any>) {
  return request({
    url: '/admin/activity/create',
    method: 'post',
    data
  })
}

// 更新活动状态
export function updateActivityStatus(id: number, activityType: string, status: string) {
  return request({
    url: `/admin/activity/status/${id}`,
    method: 'put',
    params: { activityType, status }
  })
}
