import request from '@/utils/request'

export function getAddressList() {
  return request({
    url: '/user/address/list',
    method: 'get'
  })
}

export function getDefaultAddress() {
  return request({
    url: '/user/address/default',
    method: 'get'
  })
}

export function addAddress(data: any) {
  return request({
    url: '/user/address',
    method: 'post',
    data
  })
}

export function updateAddress(data: any) {
  return request({
    url: '/user/address',
    method: 'put',
    data
  })
}

export function deleteAddress(id: number) {
  return request({
    url: `/user/address/${id}`,
    method: 'delete'
  })
}
