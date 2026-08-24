package com.maket.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 物流信息实体
 */
@Data
@TableName("t_logistics_info")
public class LogisticsInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderSn; // 订单编号
    private String logisticsNo; // 物流单号
    private String logisticsCompany; // 物流公司代码（SF-顺丰, YTO-圆通, ZTO-中通, STO-申通, YD-韵达, EMS-邮政）
    private String logisticsName; // 物流公司名称
    private Integer status; // 物流状态：0-待揽收, 1-已揽收, 2-运输中, 3-派送中, 4-已签收, 5-异常
    private String statusDesc; // 状态描述
    private String receiverName; // 收货人
    private String receiverPhone; // 收货人电话
    private String receiverAddress; // 收货地址
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}