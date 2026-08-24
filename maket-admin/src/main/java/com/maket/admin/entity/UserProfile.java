package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户画像实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_profile")
public class UserProfile extends BaseEntity {

    private Long userId;
    private String nickname;
    private String phone;
    private Integer gender; // 0未知 1男 2女
    private Integer ageGroup; // 年龄组 1-18 2-25 3-35 4-45 5-55 6-65+
    private String region; // 地区
    private Integer level; // 会员等级
    private Integer points; // 当前积分
    private BigDecimal totalSpent; // 累计消费
    private Integer orderCount; // 订单数量
    private Integer favoriteCount; // 收藏数量
    private Integer couponCount; // 优惠券数量
    private LocalDateTime lastVisitTime; // 最后访问时间
    private LocalDateTime lastBuyTime; // 最后购买时间
    private String interestTags; // 兴趣标签（JSON）
    private String deviceType; // 设备类型
    private String channel; // 注册渠道
}