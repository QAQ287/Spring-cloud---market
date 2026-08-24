import request from '@/utils/request'

// 获取购物车列表
export function getCartList() {
  return request({
    url: '/cart/list',
    method: 'get'
  })
}

// 获取选中商品（结算）
export function getSelectedItems() {
  return request({
    url: '/cart/selected',
    method: 'get'
  })
}

// 添加到购物车
export function addToCart(data: any) {
  return request({
    url: '/cart/add',
    method: 'post',
    data
  })
}

// 更新数量
// 注意：skuId 是雪花算法长 ID，必须用 string 传递，否则会精度丢失
export function updateQuantity(skuId: number | string, quantity: number) {
  return request({
    url: `/cart/update/${skuId}`,
    method: 'put',
    params: { quantity }
  })
}

// 删除商品
export function removeFromCart(skuIds: Array<number | string>) {
  return request({
    url: '/cart/remove',
    method: 'delete',
    data: skuIds
  })
}

// 选中/取消选中
export function toggleSelected(skuId: number | string, selected: boolean) {
  return request({
    url: `/cart/select/${skuId}`,
    method: 'put',
    params: { selected }
  })
}

// 全选/取消全选
export function toggleAllSelected(selected: boolean) {
  return request({
    url: '/cart/select/all',
    method: 'put',
    params: { selected }
  })
}
