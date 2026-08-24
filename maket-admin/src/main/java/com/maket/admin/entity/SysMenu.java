package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * RBAC 菜单/权限
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_menu")
public class SysMenu extends BaseEntity {
    private Long parentId;
    private String menuName;
    private String path;
    private String component;
    private String perms; // 权限标识
    private Integer menuType; // 0目录 1菜单 2按钮
    private String icon;
    private Integer sort;
    private Integer visible; // 0隐藏 1显示
    private Integer status;
}
