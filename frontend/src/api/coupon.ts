import request from '@/utils/request'

export function getAvailableCoupons() {
  return request({
    url: '/marketing/coupon/available',
    method: 'get'
  })
}

export function receiveCoupon(couponId: number) {
  return request({
    url: `/marketing/coupon/receive/${couponId}`,
    method: 'post'
  })
}

export function getUserCoupons(status?: number) {
  return request({
    url: '/marketing/coupon/mine',
    method: 'get',
    params: { status }
  })
}

export function useCoupon(couponId: number, orderAmount: number) {
  return request({
    url: `/marketing/coupon/use/${couponId}`,
    method: 'post',
    params: { orderAmount }
  })
}
