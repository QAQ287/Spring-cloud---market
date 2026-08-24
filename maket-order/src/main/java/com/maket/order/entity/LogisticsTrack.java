package com.maket.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 物流轨迹实体
 */
@Data
@TableName("t_logistics_track")
public class LogisticsTrack {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String logisticsNo; // 物流单号
    private String orderSn; // 订单编号
    private String status; // 当前状态
    private String description; // 状态描述
    private String location; // 所在位置
    private LocalDateTime trackTime; // 轨迹时间
    private LocalDateTime createTime;
}