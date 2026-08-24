package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 分销记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_distribution_record")
public class DistributionRecord extends BaseEntity {

    private Long activityId;
    private Long orderId;
    private Long distributorId; // 分销员ID
    private Long buyerId; // 购买用户ID
    private BigDecimal commission; // 佣金金额
    private BigDecimal orderAmount; // 订单金额
    private Integer status; // 0待结算 1已结算 2已退款
    private String remark;
}