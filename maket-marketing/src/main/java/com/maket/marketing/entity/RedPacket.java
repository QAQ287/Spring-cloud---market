package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 红包
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_red_packet")
public class RedPacket extends BaseEntity {
    /** 红包名称 */
    private String name;
    /** 红包金额 */
    private BigDecimal amount;
    /** 发行总量 */
    private Integer totalCount;
    /** 已领取数量 */
    private Integer receivedCount;
    /** 已使用数量 */
    private Integer usedCount;
    /** 每人限领 */
    private Integer perLimit;
    /** 最低使用金额（0=无门槛） */
    private BigDecimal minAmount;
    /** 开始时间 */
    private LocalDateTime startTime;
    /** 结束时间 */
    private LocalDateTime endTime;
    /** 状态 0禁用 1启用 */
    private Integer status;
    /** 所属店铺（平台红包为null） */
    private Long storeId;
    /** 使用范围 0全场 1指定分类 2指定商品 */
    private Integer useScope;
    /** 适用范围ID列表JSON */
    private String scopeIds;
}
