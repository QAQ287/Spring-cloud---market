import request from '@/utils/request'

export function createPayOrder(orderSn: string, amount: number, payChannel: number) {
  return request({
    url: '/pay/create',
    method: 'post',
    params: { orderSn, amount, payChannel }
  })
}

export function getPayStatus(orderSn: string) {
  return request({
    url: `/pay/status/${orderSn}`,
    method: 'get'
  })
}

export function mockPayNotify(_orderSn: string, payChannel: number, paySn: string) {
  const url = payChannel === 0 ? '/pay/notify/wechat' : '/pay/notify/alipay'
  return request({
    url,
    method: 'post',
    params: { paySn, tradeNo: `MOCK_${paySn}` },
    data: 'mock_notify_data'
  })
}
