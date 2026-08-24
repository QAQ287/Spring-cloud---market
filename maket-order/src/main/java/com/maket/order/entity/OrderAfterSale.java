package com.maket.order.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 售后单
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_order_after_sale")
public class OrderAfterSale extends BaseEntity {

    private String afterSaleSn; // 售后编号
    private Long orderId;
    private String orderSn;
    private Long orderItemId;
    private Long userId;
    private Long storeId;
    private Integer type; // 0仅退款 1退货退款 2换货
    private Integer status; // 0待审核 1待退货 2待收货 3已完成 4已拒绝
    private BigDecimal refundAmount;
    private String reason;
    private String description;
    private String images; // 凭证图片
    private String expressCompany; // 退货快递
    private String expressNo; // 退货单号
    private String rejectReason; // 拒绝原因

    // 非数据库字段：前端展示用
    @TableField(exist = false)
    private String productName;
    @TableField(exist = false)
    private String productImage;
}
