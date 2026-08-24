import request from '@/utils/request'

// ==================== 店铺 ====================

// 获取我的店铺信息
export function getMyStore() {
  return request({ url: '/store/mine', method: 'get' })
}

// 更新店铺信息
export function updateStore(data: any) {
  return request({ url: '/store/update', method: 'put', data })
}

// 商家数据看板
export function getStoreDashboard() {
  return request({ url: '/store/dashboard', method: 'get' })
}

// 商家仪表盘（来自StoreManageController）
export function getManageDashboard() {
  return request({ url: '/store/manage/dashboard', method: 'get' })
}

// 商家仪表盘：近30天销量与营收趋势
export function getSalesTrend(days = 30) {
  return request({ url: '/store/manage/dashboard/sales-trend', method: 'get', params: { days } })
}

// 商家仪表盘：订单状态分布
export function getOrderStatusDist() {
  return request({ url: '/store/manage/dashboard/order-status-dist', method: 'get' })
}

// ==================== 商品管理（B端） ====================

// 商家商品列表
export function getMerchantProductList(params: any) {
  return request({ url: '/product/merchant/list', method: 'get', params })
}

// 商家创建商品
export function createProduct(data: any) {
  return request({ url: '/product/merchant/create', method: 'post', data })
}

// 商家更新商品
export function updateProduct(data: any) {
  return request({ url: '/product/merchant/update', method: 'put', data })
}

// 商家删除商品（软删除）
export function deleteProduct(id: number | string) {
  return request({ url: `/product/merchant/${id}`, method: 'delete' })
}

// 商家调整商品库存（专用接口，避免走updateProduct导致SKU/库存存不进）
export function updateProductStock(spuId: number | string, stock: number) {
  return request({ url: `/product/merchant/stock/${spuId}`, method: 'put', params: { stock } })
}

// 商品上架/下架
export function toggleProductStatus(id: number | string, status: number) {
  return request({ url: `/product/merchant/status/${id}`, method: 'put', params: { status } })
}

// 锁定库存
// 注意：skuId 是雪花算法长 ID，必须用 string 传递
export function lockStock(skuId: number | string, count: number) {
  return request({ url: `/product/stock/lock/${skuId}`, method: 'post', params: { count } })
}

// 释放库存
export function unlockStock(skuId: number | string, count: number) {
  return request({ url: `/product/stock/unlock/${skuId}`, method: 'post', params: { count } })
}

// 确认库存扣减
export function confirmStock(skuId: number | string, count: number) {
  return request({ url: `/product/stock/confirm/${skuId}`, method: 'post', params: { count } })
}

// ==================== 订单管理（B端） ====================

// 商家订单列表
export function getStoreOrderList(params: any) {
  return request({ url: '/order/store/list', method: 'get', params })
}

// 商家发货
export function deliveryOrder(orderSn: string, expressCompany: string, expressNo: string) {
  return request({
    url: `/order/delivery/${orderSn}`,
    method: 'post',
    params: { expressCompany, expressNo }
  })
}

// 今日订单统计
export function getTodayOrderStats() {
  return request({ url: '/order/stats/today', method: 'get' })
}

// 营收统计
export function getRevenueStats() {
  return request({ url: '/order/stats/revenue', method: 'get' })
}

// ==================== 营销管理 ====================

// 创建优惠券
export function createCoupon(data: any) {
  return request({ url: '/marketing/coupon/create', method: 'post', data })
}

// 获取商家优惠券列表
export function getStoreCoupons(params?: any) {
  return request({ url: '/marketing/coupon/list', method: 'get', params })
}

// 更新优惠券
export function updateCoupon(data: any) {
  return request({ url: '/marketing/coupon/update', method: 'put', data })
}

// 创建满减活动
export function createFullReduction(data: any) {
  return request({ url: '/marketing/full-reduction/create', method: 'post', data })
}

// 获取满减活动列表
export function getFullReductions(params?: any) {
  return request({ url: '/marketing/full-reduction/list', method: 'get', params })
}

// 创建秒杀活动
export function createSeckill(data: any) {
  return request({ url: '/marketing/seckill/create', method: 'post', data })
}

// 获取秒杀活动列表
export function getSeckillList(params?: any) {
  return request({ url: '/marketing/seckill/list', method: 'get', params })
}

// 预热秒杀库存
export function warmUpSeckillStock(activityId: number) {
  return request({ url: `/marketing/seckill/${activityId}/warmup`, method: 'post' })
}

// 创建拼团活动
export function createGroupBuy(data: any) {
  return request({ url: '/marketing/group-buy/create', method: 'post', data })
}

// 获取拼团活动列表
export function getGroupBuyList(params?: any) {
  return request({ url: '/marketing/group-buy/list', method: 'get', params })
}

// 创建预售活动
export function createPresale(data: any) {
  return request({ url: '/marketing/presale/create', method: 'post', data })
}

// 获取预售活动列表
export function getPresaleList(params?: any) {
  return request({ url: '/marketing/presale/list', method: 'get', params })
}

// 创建组合套餐
export function createCombo(data: any) {
  return request({ url: '/marketing/combo', method: 'post', data })
}

// 获取组合套餐列表
export function getComboList(params?: any) {
  return request({ url: '/marketing/combo/list', method: 'get', params })
}

// 创建分销活动
export function createDistribution(data: any) {
  return request({ url: '/marketing/distribution/create', method: 'post', data })
}

// 获取分销活动列表
export function getDistributionList(params?: any) {
  return request({ url: '/marketing/distribution/list', method: 'get', params })
}

// ==================== 售后处理 ====================

// 获取售后申请列表
export function getAfterSaleList(params?: any) {
  return request({ url: '/order/store/after-sale/list', method: 'get', params })
}

// 售后审核
export function auditAfterSale(id: number, status: number, reason?: string) {
  return request({
    url: `/order/store/after-sale/audit/${id}`,
    method: 'post',
    params: { status, reason }
  })
}
