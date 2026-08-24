package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_coupon")
public class Coupon extends BaseEntity {
    private String name;
    private Integer type; // 0满减券 1折扣券 2无门槛券
    private BigDecimal discountAmount; // 优惠金额
    private BigDecimal discountRate; // 折扣比例
    private BigDecimal minAmount; // 最低消费金额
    private Integer totalCount; // 发行总量
    private Integer receivedCount; // 已领取数量
    private Integer usedCount; // 已使用数量
    private Integer perLimit; // 每人限领
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status; // 0禁用 1启用
    private Long storeId; // 所属店铺（平台券为null）
    private Integer useScope; // 0全场 1指定分类 2指定商品
    private String scopeIds; // 适用范围ID列表JSON
    private String description; // 活动描述
}
