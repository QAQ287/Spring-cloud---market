package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * RBAC 角色
 *
 * 说明：数据库表 t_sys_role 的列名为 role_key，
 * 为兼容历史代码保留 roleCode 字段，通过 @TableField 映射到 role_key 列。
 * 新代码应统一使用 roleKey。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_role")
public class SysRole extends BaseEntity {
    private String roleName;

    /** 兼容字段：映射到数据库 role_key 列，新代码请使用 roleKey */
    @TableField("role_key")
    private String roleCode;

    private String roleKey;
    private Integer sort;
    private Integer status; // 0禁用 1正常
    private String remark;
}
