package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀活动
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_seckill_activity")
public class SeckillActivity extends BaseEntity {
    private String name;
    private Long productId;
    private Long skuId;
    private BigDecimal seckillPrice; // 秒杀价
    private Integer totalStock; // 秒杀总库存
    private Integer availableStock; // 可用库存
    private Integer limitPerUser; // 每人限购
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status; // 0未开始 1进行中 2已结束
    private Long storeId;
    private String description; // 活动描述
}
