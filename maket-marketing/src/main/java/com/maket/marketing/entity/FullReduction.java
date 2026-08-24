package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 满减促销活动
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_full_reduction")
public class FullReduction extends BaseEntity {
    /** 活动名称 */
    private String name;
    /** 满减类型 0满减 1满折 2每满减 */
    private Integer type;
    /** 满足金额 */
    private BigDecimal meetAmount;
    /** 减免金额 */
    private BigDecimal reduceAmount;
    /** 折扣率（满折类型使用） */
    private BigDecimal discountRate;
    /** 是否可叠加优惠券 0否 1是 */
    private Integer stackable;
    /** 开始时间 */
    private LocalDateTime startTime;
    /** 结束时间 */
    private LocalDateTime endTime;
    /** 状态 0禁用 1启用 */
    private Integer status;
    /** 所属店铺（平台活动为null） */
    private Long storeId;
    /** 适用范围 0全场 1指定分类 2指定商品 */
    private Integer useScope;
    /** 适用范围ID列表JSON */
    private String scopeIds;
    /** 优先级（数字越小优先级越高） */
    private Integer priority;
    /** 活动描述 */
    private String description;
}
