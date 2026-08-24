package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统字典
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_dict")
public class SysDict extends BaseEntity {
    private String dictCode;
    private String dictName;
    private String itemKey;
    private String itemValue;
    private String cssClass;
    private Integer sort;
    private Integer status;
    private String remark;
}
