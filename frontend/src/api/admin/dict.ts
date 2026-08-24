import request from '@/utils/request'

// 字典接口类型
export interface SysDict {
  id?: number
  dictCode: string
  dictName: string
  itemKey: string
  itemValue: string
  cssClass?: string
  sort: number
  status: number
  remark?: string
}

// 获取字典列表
export function getDictList(dictCode?: string) {
  return request<SysDict[]>({
    url: '/admin/dict/list',
    method: 'get',
    params: dictCode ? { dictCode } : undefined
  })
}

// 根据字典编码获取字典项
export function getDictItems(dictCode: string) {
  return request<SysDict[]>({
    url: `/admin/dict/items/${dictCode}`,
    method: 'get'
  })
}

// 根据ID获取字典
export function getDictById(id: number) {
  return request<SysDict>({
    url: `/admin/dict/${id}`,
    method: 'get'
  })
}

// 创建字典
export function createDict(data: SysDict) {
  return request({
    url: '/admin/dict',
    method: 'post',
    data
  })
}

// 更新字典
export function updateDict(data: SysDict) {
  return request({
    url: '/admin/dict',
    method: 'put',
    data
  })
}

// 删除字典
export function deleteDict(id: number) {
  return request({
    url: `/admin/dict/${id}`,
    method: 'delete'
  })
}
