import request from '@/utils/request'

export interface FullReduction {
  id: number
  name: string
  type: number // 0满减 1满折 2每满减
  meetAmount: number
  reduceAmount: number
  discountRate: number
  stackable: number // 0不可叠加 1可叠加
  startTime: string
  endTime: string
  status: number
  storeId: number | null
  useScope: number
  scopeIds: string
  priority: number
}

// 获取进行中的满减活动
export function getActiveFullReductions() {
  return request<FullReduction[]>({
    url: '/marketing/full-reduction/active',
    method: 'get'
  })
}

// 计算满减优惠金额
export function calculateFullReduction(orderAmount: number, storeId?: number) {
  return request<number>({
    url: '/marketing/full-reduction/calculate',
    method: 'get',
    params: { orderAmount, storeId }
  })
}
