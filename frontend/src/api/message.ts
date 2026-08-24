import request from '@/utils/request'

export function getMessageList(page = 1, size = 20, type?: number) {
  return request({
    url: '/message/list',
    method: 'get',
    params: { page, size, type }
  })
}

export function getUnreadCount() {
  return request({
    url: '/message/unread/count',
    method: 'get'
  })
}

export function markAsRead(id: number) {
  return request({
    url: `/message/read/${id}`,
    method: 'put'
  })
}

export function markAllAsRead() {
  return request({
    url: '/message/read/all',
    method: 'put'
  })
}

export function deleteMessage(id: number) {
  return request({
    url: `/message/${id}`,
    method: 'delete'
  })
}
