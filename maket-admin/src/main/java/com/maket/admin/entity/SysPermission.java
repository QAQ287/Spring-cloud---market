package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * RBAC 权限点
 *
 * 用于细粒度接口权限校验（升级到 B 方案时使用）。
 * AAA 阶段不参与校验，仅维护数据为后续扩展铺路。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_permission")
public class SysPermission extends BaseEntity {
    private Long parentId;
    private String permissionName;
    /** 权限码，如 user:list、user:delete */
    private String permissionCode;
    /** 类型：1菜单 2按钮 */
    private Integer type;
    private Integer sort;
    private Integer status;
    private String remark;
}
