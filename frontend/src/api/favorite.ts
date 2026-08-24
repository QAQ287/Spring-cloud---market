import request from '@/utils/request'

export function toggleFavorite(productId: number | string, type = 0, productName?: string, productImage?: string, productPrice?: number) {
  return request({
    url: '/user/favorite/toggle',
    method: 'post',
    params: { productId, type, productName, productImage, productPrice }
  })
}

export function checkFavorite(productId: number | string) {
  return request({
    url: '/user/favorite/check',
    method: 'get',
    params: { productId }
  })
}

export function getFavoriteList(page = 1, size = 10, type?: number) {
  return request({
    url: '/user/favorite/list',
    method: 'get',
    params: { page, size, type }
  })
}
