package com.maket.order.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单主表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_order")
public class Order extends BaseEntity {

    private String orderSn; // 订单编号
    private Long userId;
    private Long storeId;
    private String storeName;

    // 金额信息
    private BigDecimal totalAmount; // 商品总金额
    private BigDecimal payAmount; // 实付金额
    private BigDecimal freightAmount; // 运费
    private BigDecimal discountAmount; // 优惠金额
    private BigDecimal couponAmount; // 优惠券金额
    private Long couponId; // 使用的优惠券ID
    private BigDecimal redPacketAmount; // 红包金额
    private Long redPacketId; // 使用的红包ID
    private BigDecimal fullReductionAmount; // 满减金额

    // 收货信息
    private String receiverName;
    private String receiverPhone;
    private String receiverProvince;
    private String receiverCity;
    private String receiverDistrict;
    private String receiverDetailAddress;

    // 状态信息
    private Integer status; // 0待付款 1待发货 2待收货 3已完成 4已取消 5售后中
    private Integer payType; // 0微信 1支付宝 2余额
    private String paySn; // 支付流水号
    private LocalDateTime payTime;
    private LocalDateTime deliveryTime; // 发货时间
    private LocalDateTime receiveTime; // 收货时间
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
    private String cancelReason;

    // 物流信息
    private String expressCompany;
    private String expressNo;

    // 其他
    private String remark; // 买家备注
    private String sellerRemark; // 卖家备注
    private Integer orderType; // 0普通 1秒杀 2拼团 3预售
    private Integer source; // 来源 0PC 1H5 2小程序 3APP
    private Integer usePoints; // 使用积分

    @Version
    private Integer version;

    @TableField(exist = false)
    private List<OrderItem> items;
}
