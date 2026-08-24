import request from '@/utils/request'

// 系统配置接口类型
export interface SysConfig {
  id?: number
  configName: string
  configKey: string
  configValue: string
  configType: string    // basic/order/pay/marketing/cart/points/security/maintenance
  remark?: string
  isSystem?: number     // 0可删 1内置
}

// 获取配置列表
export function getConfigList(configType?: string) {
  return request<SysConfig[]>({
    url: '/admin/config/list',
    method: 'get',
    params: configType ? { configType } : undefined
  })
}

// 根据key获取配置值
export function getConfigValue(key: string) {
  return request<string>({
    url: `/admin/config/${key}`,
    method: 'get'
  })
}

// 保存配置
export function saveConfig(data: SysConfig) {
  return request({
    url: '/admin/config',
    method: 'post',
    data
  })
}
