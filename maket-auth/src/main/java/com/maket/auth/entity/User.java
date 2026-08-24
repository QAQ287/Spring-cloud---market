package com.maket.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user")
public class User extends BaseEntity {

    private String username;
    @JsonIgnore
    private String password;
    private String nickname;
    private String avatar;
    private String phone;
    private String email;
    private Integer gender; // 0未知 1男 2女
    private Integer status; // 0禁用 1正常
    private Integer userType; // 0普通用户 1商家 2管理员
    private Integer level; // 会员等级
    private Integer points; // 积分
    private LocalDateTime lastLoginTime;
    private String lastLoginIp;
    private Integer commentBanned; // 禁止评论 0否 1是
    private Integer orderBanned;   // 禁止下单 0否 1是
    private java.math.BigDecimal purchaseLimit; // 购买金额上限 NULL=不限制

    /** 激活Token（员工首次登录激活用，一次性，24h过期） */
    private String activationToken;
    /** Token过期时间 */
    private LocalDateTime activationExpireTime;
}
