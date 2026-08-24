package com.maket.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.maket.common.entity.BaseEntity;
import lombok.EqualsAndHashCode;

/**
 * 用户积分记录
 */
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_points_log")
public class UserPointsLog extends BaseEntity {

    private Long userId;
    private Integer points; // 积分变动值（正为增加，负为减少）
    private Integer type; // 0签到 1购物 2活动 3退款
    private String description;
    private Long orderId;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }
}
