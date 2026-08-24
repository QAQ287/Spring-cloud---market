package com.maket.store.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商家账单
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_store_bill")
public class StoreBill extends BaseEntity {

    private Long storeId; // 店铺ID
    private String billNo; // 账单编号
    private Integer billType; // 账单类型 0日结 1周结 2月结
    private LocalDateTime billStartDate; // 账单开始日期
    private LocalDateTime billEndDate; // 账单结束日期
    private BigDecimal totalOrderAmount; // 订单总金额
    private BigDecimal totalRefundAmount; // 退款总金额
    private BigDecimal platformFee; // 平台服务费
    private BigDecimal commission; // 佣金
    private BigDecimal settlementAmount; // 结算金额
    private Integer status; // 状态 0待结算 1已结算 2已打款
    private LocalDateTime settlementTime; // 结算时间
    private String remark;
}