package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 营销效果统计实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_marketing_effect")
public class MarketingEffect extends BaseEntity {

    private Long activityId; // 活动ID
    private String activityName; // 活动名称
    private Integer activityType; // 活动类型 0优惠券 1秒杀 2拼团 3分销 4预售
    private LocalDateTime startTime; // 活动开始时间
    private LocalDateTime endTime; // 活动结束时间
    private Long exposureCount; // 曝光次数
    private Long clickCount; // 点击次数
    private Long participateCount; // 参与人数
    private Long orderCount; // 订单数量
    private BigDecimal orderAmount; // 订单金额
    private BigDecimal couponCost; // 优惠券成本
    private BigDecimal revenue; // 营收
    private BigDecimal roi; // ROI
}