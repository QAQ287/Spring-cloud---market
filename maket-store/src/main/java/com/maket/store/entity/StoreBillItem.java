package com.maket.store.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 账单明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_store_bill_item")
public class StoreBillItem extends BaseEntity {

    private Long billId; // 账单ID
    private Long orderId; // 订单ID
    private String orderSn; // 订单编号
    private BigDecimal orderAmount; // 订单金额
    private BigDecimal refundAmount; // 退款金额
    private BigDecimal platformFee; // 平台服务费
    private BigDecimal commission; // 佣金
    private BigDecimal netAmount; // 净收入
    private Integer type; // 类型 0订单 1退款
}