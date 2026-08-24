package com.maket.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单明细历史归档表（与 t_order_item 字段一致，归档数据只读）
 */
@Data
@TableName("t_order_item_history")
public class OrderItemHistory implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long orderId;
    private String orderSn;
    private Long spuId;
    private Long skuId;
    private String productName;
    private String productImage;
    private String skuSpec;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal totalPrice;
    private Long storeId;
    private Integer isRefund;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String createBy;
    private String updateBy;
    private LocalDateTime archiveTime;

    @TableField(exist = false)
    private List<OrderItemHistory> items;
}
