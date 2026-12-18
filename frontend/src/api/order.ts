import request from '@/utils/request'

// 创建订单
export function createOrder(data: any) {
  return request({
    url: '/order/create',
    method: 'post',
    data
  })
}

export function getOrderStats() {
  return request({
    url: '/order/stats',
    method: 'get'
  })
}

// 获取订单列表
export function getOrderList(params: any) {
  return request({
    url: '/order/list',
    method: 'get',
    params
  })
}

// 获取订单详情
export function getOrderDetail(orderSn: string) {
  return request({
    url: `/order/detail/${orderSn}`,
    method: 'get'
  })
}

// 获取订单明细
export function getOrderItems(orderSn: string) {
  return request({
    url: `/order/items/${orderSn}`,
    method: 'get'
  })
}

// 取消订单
export function cancelOrder(orderSn: string, reason: string) {
  return request({
    url: `/order/cancel/${orderSn}`,
    method: 'post',
    params: { reason }
  })
}

// 确认收货
export function confirmReceive(orderSn: string) {
  return request({
    url: `/order/confirm/${orderSn}`,
    method: 'post'
  })
}
