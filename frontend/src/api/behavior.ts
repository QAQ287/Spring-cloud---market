import request from '@/utils/request'

/**
 * 行为类型
 * 0-浏览 1-点击 2-搜索 3-加购 4-购买 5-收藏 6-分享
 */
export type BehaviorType = 0 | 1 | 2 | 3 | 4 | 5 | 6

/**
 * 目标类型
 * 0-商品 1-店铺 2-分类 3-活动
 */
export type TargetType = 0 | 1 | 2 | 3

/**
 * 记录用户行为
 */
export function recordBehavior(data: {
  behaviorType: BehaviorType
  // 雪花ID超过 JS Number 安全整数时以字符串传输（Jackson 可自动转 Long）
  targetId: number | string
  targetType: TargetType
  pageUrl?: string
  referrer?: string
}) {
  return request({
    url: '/behavior/record',
    method: 'post',
    data: {
      ...data,
      pageUrl: data.pageUrl || window.location.href,
      referrer: data.referrer || document.referrer
    }
  })
}

/**
 * 获取用户行为统计
 */
export function getBehaviorStats() {
  return request({
    url: '/behavior/stats',
    method: 'get'
  })
}

/**
 * 获取浏览历史
 */
export function deleteBrowseHistory(id: number | string) {
  return request({
    url: `/behavior/history/${id}`,
    method: 'delete'
  })
}

export function clearBrowseHistory() {
  return request({
    url: '/behavior/history',
    method: 'delete'
  })
}

export function getBrowseHistory(page = 1, size = 20) {
  return request({
    url: '/behavior/history',
    method: 'get',
    params: { page, size }
  })
}
