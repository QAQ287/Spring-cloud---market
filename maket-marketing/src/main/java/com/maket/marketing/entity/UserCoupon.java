package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户优惠券
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_coupon")
public class UserCoupon extends BaseEntity {
    private Long userId;
    private Long couponId;
    private Integer status; // 0未使用 1已使用 2已过期
    private Long orderId; // 使用的订单ID
    private java.time.LocalDateTime useTime;
}
