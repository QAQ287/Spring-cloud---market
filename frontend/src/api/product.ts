import request from '@/utils/request'

// 获取商品列表
export function getProductList(params: any) {
  return request({
    url: '/product/list',
    method: 'get',
    params
  })
}

// 获取商品详情
// 注意：id 必须用 string 传递，雪花算法生成的长 ID 超过 JS Number 最大安全整数（2^53-1）
// 用 Number() 转换会精度丢失，导致后端查不到记录
export function getProductDetail(id: number | string) {
  return request({
    url: `/product/detail/${id}`,
    method: 'get'
  })
}

// 获取商品SKU列表
export function getSkuQuote(skuId: number | string) {
  return request({
    url: `/product/sku/item/${skuId}`,
    method: 'get'
  })
}

export function getFreightTemplates() {
  return request({
    url: '/merchant/freight/list',
    method: 'get'
  })
}

export function getSkuList(spuId: number | string) {
  return request({
    url: `/product/sku/${spuId}`,
    method: 'get'
  })
}

// 获取商品评价列表
export function getEvaluationList(productId: number | string, page = 1, size = 10) {
  return request({
    url: `/product/evaluation/${productId}`,
    method: 'get',
    params: { page, size }
  })
}

// 提交商品评价
export function submitEvaluation(data: any) {
  return request({
    url: '/product/evaluation/submit',
    method: 'post',
    data
  })
}

// 获取分类树
export function getCategoryTree() {
  return request({
    url: '/product/category/tree',
    method: 'get'
  })
}

// 获取品牌列表
export function getBrandList() {
  return request({
    url: '/product/brand/list',
    method: 'get'
  })
}

// 搜索商品
export function searchProducts(params: any) {
  return request({
    url: '/search',
    method: 'get',
    params
  })
}

// 搜索联想
export function searchSuggest(prefix: string) {
  return request({
    url: '/search/suggest',
    method: 'get',
    params: { prefix }
  })
}

// 热搜词
export function getHotKeywords() {
  return request({
    url: '/search/hot',
    method: 'get'
  })
}

// 首页推荐商品
export function getRecommendProducts(limit = 8) {
  return request({
    url: '/product/recommend',
    method: 'get',
    params: { limit }
  })
}
