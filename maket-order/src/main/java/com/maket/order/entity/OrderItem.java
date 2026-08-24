package com.maket.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 订单明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_order_item")
public class OrderItem extends BaseEntity {

    private Long orderId;
    private String orderSn;
    private Long spuId;
    private Long skuId;
    private String productName;
    private String productImage;
    private String skuSpec; // 规格
    private BigDecimal price; // 单价
    private Integer quantity;
    private BigDecimal totalPrice; // 小计
    private Long storeId;
    private Integer isRefund; // 是否退款 0否 1是
}
