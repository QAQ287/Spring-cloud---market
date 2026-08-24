import request from '@/utils/request'

export function getLogisticsByOrder(orderSn: string) {
  return request({
    url: `/logistics/order/${orderSn}`,
    method: 'get'
  })
}

export function getLogisticsTrack(orderSn: string) {
  return request({
    url: `/logistics/track/${orderSn}`,
    method: 'get'
  })
}

export function getLogisticsDetail(orderSn: string) {
  return request({
    url: `/logistics/detail/${orderSn}`,
    method: 'get'
  })
}
