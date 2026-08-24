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
 * 订单历史归档表（与 t_order 字段一致，不含 version/logic_delete 字段，归档数据只读）
 *
 * <p>归档策略：已完结（status=3）或已取消（status=4）且完结/取消时间超过 {@code archive.after-days} 的订单，
 * 由定时任务迁移到 t_order_history / t_order_item_history 表，原表数据删除。</p>
 */
@Data
@TableName("t_order_history")
public class OrderHistory implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String orderSn;
    private Long userId;
    private Long storeId;
    private String storeName;

    private BigDecimal totalAmount;
    private BigDecimal payAmount;
    private BigDecimal freightAmount;
    private BigDecimal discountAmount;
    private BigDecimal couponAmount;
    private Long couponId;
    private BigDecimal redPacketAmount;
    private Long redPacketId;
    private BigDecimal fullReductionAmount;

    private String receiverName;
    private String receiverPhone;
    private String receiverProvince;
    private String receiverCity;
    private String receiverDistrict;
    private String receiverDetailAddress;

    private Integer status;
    private Integer payType;
    private String paySn;
    private LocalDateTime payTime;
    private LocalDateTime deliveryTime;
    private LocalDateTime receiveTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
    private String cancelReason;

    private String expressCompany;
    private String expressNo;

    private String remark;
    private String sellerRemark;
    private Integer orderType;
    private Integer source;
    private Integer usePoints;

    /** 原表创建时间（归档保留） */
    private LocalDateTime createTime;
    /** 原表更新时间（归档保留） */
    private LocalDateTime updateTime;
    private String createBy;
    private String updateBy;
    /** 归档时间（本次迁移到归档表的时间） */
    private LocalDateTime archiveTime;

    @TableField(exist = false)
    private List<OrderItemHistory> items;
}
