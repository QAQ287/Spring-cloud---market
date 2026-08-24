import request from '@/utils/request'

export function applyAfterSale(data: any) {
  return request({
    url: '/order/after-sale/apply',
    method: 'post',
    data
  })
}
