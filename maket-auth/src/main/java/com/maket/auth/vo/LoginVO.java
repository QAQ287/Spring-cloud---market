package com.maket.auth.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录响应VO
 */
@Data
public class LoginVO {
    private String token;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private Integer userType;
    private Integer level;
    private Integer points;
    private LocalDateTime lastLoginTime;
}
