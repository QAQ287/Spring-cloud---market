package com.maket.pay.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_pay_order")
public class PayOrder extends BaseEntity {
    private String paySn; // 支付流水号
    private String orderSn; // 订单编号
    private Long userId;
    private BigDecimal amount;
    private Integer payChannel; // 0微信 1支付宝 2余额
    private Integer status; // 0待支付 1支付成功 2支付失败 3已退款
    private String tradeNo; // 第三方交易号
    private LocalDateTime payTime;
    private String notifyData; // 回调原始数据
}
