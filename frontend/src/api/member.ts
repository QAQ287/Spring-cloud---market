import request from '@/utils/request'

export function getMyBenefits() {
  return request({
    url: '/member/my-benefits',
    method: 'get'
  })
}

export function getBenefitsByLevel(level: number) {
  return request({
    url: `/member/benefits/level/${level}`,
    method: 'get'
  })
}
