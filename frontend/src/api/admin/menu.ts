import request from '@/utils/request'

// 菜单接口类型
export interface SysMenu {
  id?: number
  parentId: number
  menuName: string
  path?: string
  component?: string
  perms?: string
  menuType: number
  icon?: string
  sort: number
  visible: number
  status: number
  children?: SysMenu[]
}

// 获取菜单列表
export function getMenuList() {
  return request<SysMenu[]>({
    url: '/admin/menu/list',
    method: 'get'
  })
}

// 创建菜单
export function createMenu(data: SysMenu) {
  return request({
    url: '/admin/menu',
    method: 'post',
    data
  })
}

// 更新菜单
export function updateMenu(data: SysMenu) {
  return request({
    url: '/admin/menu',
    method: 'put',
    data
  })
}

// 删除菜单
export function deleteMenu(id: number) {
  return request({
    url: `/admin/menu/${id}`,
    method: 'delete'
  })
}
