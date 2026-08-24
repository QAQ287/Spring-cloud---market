import request from '@/utils/request'

// 渠道接口类型
export interface SysChannel {
  id?: number
  channelCode: string
  channelName: string
  channelType?: string      // social/search/offline/live/miniapp/app/h5/pc
  channelGroup?: string     // platform/marketing/payment
  utmSource?: string        // UTM来源标识
  landingPage?: string       // 专属落地页URL
  commissionRule?: string   // 分佣规则(JSON)
  trackingCode?: string     // 渠道追踪码
  description?: string      // 渠道说明
  config: string            // 配置参数(JSON)
  status: number
}

// 获取渠道列表
export function getChannelList(channelGroup?: string) {
  return request<SysChannel[]>({
    url: '/admin/channel/list',
    method: 'get',
    params: channelGroup ? { channelGroup } : undefined
  })
}

// 根据ID获取渠道
export function getChannelById(id: number) {
  return request<SysChannel>({
    url: `/admin/channel/${id}`,
    method: 'get'
  })
}

// 创建渠道
export function createChannel(data: SysChannel) {
  return request({
    url: '/admin/channel',
    method: 'post',
    data
  })
}

// 更新渠道
export function updateChannel(data: SysChannel) {
  return request({
    url: '/admin/channel',
    method: 'put',
    data
  })
}

// 删除渠道
export function deleteChannel(id: number) {
  return request({
    url: `/admin/channel/${id}`,
    method: 'delete'
  })
}

// 更新渠道状态
export function updateChannelStatus(id: number, status: number) {
  return request({
    url: `/admin/channel/${id}/status`,
    method: 'put',
    params: { status }
  })
}
