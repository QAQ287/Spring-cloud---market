package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户红包
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_red_packet")
public class UserRedPacket extends BaseEntity {
    /** 用户ID */
    private Long userId;
    /** 红包ID */
    private Long redPacketId;
    /** 状态 0未使用 1已使用 2已过期 */
    private Integer status;
    /** 使用的订单ID */
    private Long orderId;
    /** 使用时间 */
    private LocalDateTime useTime;
}
