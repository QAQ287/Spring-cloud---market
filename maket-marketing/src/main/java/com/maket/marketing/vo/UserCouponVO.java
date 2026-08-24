package com.maket.marketing.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户优惠券VO（含优惠券详情）
 */
@Data
public class UserCouponVO {
    // 用户优惠券记录ID
    private Long id;
    private Long userId;
    private Long couponId;
    // 用户领取状态：0未使用 1已使用 2已过期
    private Integer status;
    private Long orderId;
    private LocalDateTime useTime;
    private LocalDateTime createTime;

    // 优惠券详情
    private String name;
    // 0满减券 1折扣券 2无门槛券
    private Integer type;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private BigDecimal minAmount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
