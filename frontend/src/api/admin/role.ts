import request from '@/utils/request'

// 角色接口类型
export interface SysRole {
  id?: number
  roleName: string
  roleKey: string
  sort: number
  status: number
  remark?: string
  createTime?: string
}

// 权限点接口类型
export interface SysPermission {
  id: number
  parentId: number
  permissionName: string
  permissionCode: string
  type: number      // 1菜单 2按钮
  sort: number
  status: number
  remark?: string
}

// 获取角色列表
export function getRoleList(params: { page: number; size: number }) {
  return request({
    url: '/admin/role/list',
    method: 'get',
    params
  })
}

// 获取当前登录用户的角色列表（用于菜单按角色渲染）
export function getCurrentUserRoles() {
  return request({
    url: '/admin/user/info',
    method: 'get'
  })
}

// 获取全部角色（下拉用，不分页）
export function getAllRoles() {
  return request({
    url: '/admin/role/all',
    method: 'get'
  })
}

// 创建角色
export function createRole(data: SysRole) {
  return request({
    url: '/admin/role',
    method: 'post',
    data
  })
}

// 更新角色
export function updateRole(data: SysRole) {
  return request({
    url: '/admin/role',
    method: 'put',
    data
  })
}

// 删除角色
export function deleteRole(id: number) {
  return request({
    url: `/admin/role/${id}`,
    method: 'delete'
  })
}

// 获取权限点列表
export function getPermissionList() {
  return request({
    url: '/admin/permission/list',
    method: 'get'
  })
}

// 查询角色已分配的权限ID列表
export function getRolePermissionIds(roleId: number) {
  return request({
    url: `/admin/role/permissions/${roleId}`,
    method: 'get'
  })
}

// 分配角色权限（全量覆盖）
export function assignRolePermissions(roleId: number, permissionIds: number[]) {
  return request({
    url: `/admin/role/permissions/${roleId}`,
    method: 'post',
    data: { permissionIds }
  })
}

// 查询用户已分配的角色ID列表
export function getUserRoleIds(userId: number) {
  return request({
    url: `/admin/user/roles/${userId}`,
    method: 'get'
  })
}

// 给用户分配角色（全量覆盖）
export function assignUserRoles(userId: number, roleIds: number[]) {
  return request({
    url: `/admin/user/roles/${userId}`,
    method: 'post',
    data: { roleIds }
  })
}
