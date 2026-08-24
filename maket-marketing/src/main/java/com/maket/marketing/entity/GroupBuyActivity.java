package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 拼团活动
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_group_buy_activity")
public class GroupBuyActivity extends BaseEntity {
    private String name;
    private Long productId;
    private Long skuId;
    private BigDecimal groupPrice; // 拼团价
    private BigDecimal originalPrice;
    private Integer groupSize; // 成团人数
    private Integer maxGroup; // 最大开团数
    private Integer currentGroup; // 当前已开团数
    private Integer limitPerUser;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    private Long storeId;
    private Integer expireHours; // 成团有效时长（小时）
    private String description; // 活动描述
}
