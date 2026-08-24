import request from '@/utils/request'

export function getQuestionList(spuId: number | string, page = 1, size = 10) {
  return request({
    url: '/question/list',
    method: 'get',
    params: { spuId, page, size }
  })
}

export function askQuestion(data: any) {
  return request({
    url: '/question/ask',
    method: 'post',
    data
  })
}
