import request from '@/utils/request'

export function getPointsBalance() {
  return request({
    url: '/points/balance',
    method: 'get'
  })
}

export function getPointsInfo() {
  return request({
    url: '/points/info',
    method: 'get'
  })
}

export function getPointsLog(page = 1, size = 10) {
  return request({
    url: '/points/log',
    method: 'get',
    params: { page, size }
  })
}

export function signIn() {
  return request({
    url: '/points/sign',
    method: 'post'
  })
}

export function getCurrentLevel() {
  return request({
    url: '/points/level',
    method: 'get'
  })
}

export function getAllLevels() {
  return request({
    url: '/points/levels',
    method: 'get'
  })
}
