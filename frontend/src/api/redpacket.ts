import request from '@/utils/request'

export interface RedPacket {
  id: number
  name: string
  amount: number
  totalCount: number
  receivedCount: number
  usedCount: number
  perLimit: number
  minAmount: number
  startTime: string
  endTime: string
  status: number
  storeId: number | null
  useScope: number
  scopeIds: string
}

export interface UserRedPacket {
  id: number
  userId: number
  redPacketId: number
  status: number // 0未使用 1已使用 2已过期
  orderId: number | null
  useTime: string | null
  createTime: string
}

// 可领取红包列表
export function getAvailableRedPackets() {
  return request<RedPacket[]>({
    url: '/marketing/redpacket/available',
    method: 'get'
  })
}

// 领取红包
export function receiveRedPacket(redPacketId: number) {
  return request({
    url: `/marketing/redpacket/receive/${redPacketId}`,
    method: 'post'
  })
}

// 我的红包
export function getUserRedPackets(status?: number) {
  return request<UserRedPacket[]>({
    url: '/marketing/redpacket/mine',
    method: 'get',
    params: status !== undefined ? { status } : undefined
  })
}

// 使用红包（下单时计算抵扣金额）
export function useRedPacket(redPacketId: number, orderAmount: number) {
  return request<number>({
    url: `/marketing/redpacket/use/${redPacketId}`,
    method: 'post',
    params: { orderAmount }
  })
}
