package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * RBAC 角色-权限关联
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_role_permission")
public class SysRolePermission extends BaseEntity {
    private Long roleId;
    private Long permissionId;
}
