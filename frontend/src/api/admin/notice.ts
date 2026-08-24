import request from '@/utils/request'

// 公告接口类型
export interface SysNotice {
  id?: number
  title: string
  subtitle?: string       // 副标题/摘要
  content: string
  type: string             // system/activity/maintain/policy/scroll/banner
  position: string         // home_top/home_popup/customer/merchant
  status: number           // 0草稿 1已发布 2已下架
  closeable?: number       // 0不可关闭 1可关闭
  effectiveTime?: string   // 生效时间
  expireTime?: string      // 失效时间
  priority?: number        // 优先级 越大越靠前
  publishTime?: string
  createTime?: string
}

// 获取公告列表
export function getNoticeList(params: { page: number; size: number; keyword?: string; type?: string; status?: number }) {
  return request({
    url: '/admin/notice/list',
    method: 'get',
    params
  })
}

// 根据ID获取公告
export function getNoticeById(id: number) {
  return request<SysNotice>({
    url: `/admin/notice/${id}`,
    method: 'get'
  })
}

// 创建公告
export function createNotice(data: SysNotice) {
  return request({
    url: '/admin/notice',
    method: 'post',
    data
  })
}

// 更新公告
export function updateNotice(data: SysNotice) {
  return request({
    url: '/admin/notice',
    method: 'put',
    data
  })
}

// 删除公告
export function deleteNotice(id: number) {
  return request({
    url: `/admin/notice/${id}`,
    method: 'delete'
  })
}

// 发布公告
export function publishNotice(id: number) {
  return request({
    url: `/admin/notice/${id}/publish`,
    method: 'put'
  })
}

// 下架公告
export function unpublishNotice(id: number) {
  return request({
    url: `/admin/notice/${id}/unpublish`,
    method: 'put'
  })
}

// 获取活跃公告
export function getActiveNotices(position?: string) {
  return request<SysNotice[]>({
    url: '/admin/notice/active',
    method: 'get',
    params: position ? { position } : undefined
  })
}
