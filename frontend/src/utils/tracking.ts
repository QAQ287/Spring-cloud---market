import { recordBehavior } from '@/api/behavior'
import { useUserStore } from '@/stores/user'

/**
 * 用户行为埋点工具
 */
export const tracking = {
  /**
   * 浏览商品（兼容 string：雪花ID过大时避免精度丢失，保留字符串传输）
   */
  viewProduct(productId: number | string) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 0,
      targetId: productId,
      targetType: 0
    }).catch(() => {})
  },

  /**
   * 点击商品
   */
  clickProduct(productId: number) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 1,
      targetId: productId,
      targetType: 0
    }).catch(() => {})
  },

  /**
   * 搜索
   */
  search(keyword: string) {
    if (!useUserStore().isLogin()) return
    // 搜索行为可以记录关键词作为扩展信息
    recordBehavior({
      behaviorType: 2,
      targetId: 0,
      targetType: 0,
      pageUrl: `/search?keyword=${encodeURIComponent(keyword)}`
    }).catch(() => {})
  },

  /**
   * 加入购物车
   */
  addToCart(productId: number) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 3,
      targetId: productId,
      targetType: 0
    }).catch(() => {})
  },

  /**
   * 购买商品
   */
  purchaseProduct(productId: number, orderId?: number) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 4,
      targetId: orderId || productId,
      targetType: 0
    }).catch(() => {})
  },

  /**
   * 收藏商品
   */
  favoriteProduct(productId: number) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 5,
      targetId: productId,
      targetType: 0
    }).catch(() => {})
  },

  /**
   * 分享商品
   */
  shareProduct(productId: number) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 6,
      targetId: productId,
      targetType: 0
    }).catch(() => {})
  },

  /**
   * 浏览店铺
   */
  viewStore(storeId: number) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 0,
      targetId: storeId,
      targetType: 1
    }).catch(() => {})
  },

  /**
   * 浏览分类
   */
  viewCategory(categoryId: number) {
    if (!useUserStore().isLogin()) return
    recordBehavior({
      behaviorType: 0,
      targetId: categoryId,
      targetType: 2
    }).catch(() => {})
  }
}
