package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统配置 - 影响系统全局或核心业务流程的开关与阈值
 * 运营可可视化修改，无需重启服务即可微调业务规则
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_config")
public class SysConfig extends BaseEntity {
    /** 配置名称 */
    private String configName;
    /** 配置键 */
    private String configKey;
    /** 配置值 */
    private String configValue;
    /**
     * 配置分组类型
     * basic=基础配置 order=订单配置 pay=支付配置 marketing=营销配置
     * cart=购物车配置 points=积分配置 security=安全配置 maintenance=维护配置
     */
    private String configType;
    /** 备注说明 */
    private String remark;
    /** 是否系统内置 0否 1是 */
    private Integer isSystem;
}
