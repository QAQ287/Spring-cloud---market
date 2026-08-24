import request from '@/utils/request'

// 省市区树节点
export interface RegionTreeNode {
  value: string
  label: string
  children?: RegionTreeNode[]
}

// 获取省市区树
export function getRegionTree() {
  return request<RegionTreeNode[]>({
    url: '/common/region/tree',
    method: 'get'
  })
}

// 根据编码获取名称
export function getRegionName(code: string) {
  return request<string>({
    url: '/common/region/name',
    method: 'get',
    params: { code }
  })
}

// 校验地址有效性
export function validateRegion(provinceCode: string, cityCode: string, districtCode: string) {
  return request<boolean>({
    url: '/common/region/validate',
    method: 'get',
    params: { provinceCode, cityCode, districtCode }
  })
}

// 获取完整地址名称
export function getFullRegionName(provinceCode: string, cityCode: string, districtCode: string) {
  return request<string>({
    url: '/common/region/full-name',
    method: 'get',
    params: { provinceCode, cityCode, districtCode }
  })
}
