package com.maket.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.maket.common.entity.BaseEntity;

import java.time.LocalDateTime;

/**
 * 用户实体（映射t_user表，供user服务内部使用）
 */
@TableName("t_user")
public class User extends BaseEntity {

    private String username;
    private String password;
    private String nickname;
    private String avatar;
    private String phone;
    private String email;
    private Integer gender;
    private Integer status;
    private Integer userType;
    private Integer level;
    private Integer points;
    private LocalDateTime lastLoginTime;
    private String lastLoginIp;
    private Integer commentBanned;
    private Integer orderBanned;
    private java.math.BigDecimal purchaseLimit;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    @JsonIgnore
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getUserType() {
        return userType;
    }

    public void setUserType(Integer userType) {
        this.userType = userType;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public LocalDateTime getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(LocalDateTime lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }

    @JsonIgnore
    public String getLastLoginIp() {
        return lastLoginIp;
    }

    public void setLastLoginIp(String lastLoginIp) {
        this.lastLoginIp = lastLoginIp;
    }

    public Integer getCommentBanned() {
        return commentBanned;
    }

    public void setCommentBanned(Integer commentBanned) {
        this.commentBanned = commentBanned;
    }

    public Integer getOrderBanned() {
        return orderBanned;
    }

    public void setOrderBanned(Integer orderBanned) {
        this.orderBanned = orderBanned;
    }

    public java.math.BigDecimal getPurchaseLimit() {
        return purchaseLimit;
    }

    public void setPurchaseLimit(java.math.BigDecimal purchaseLimit) {
        this.purchaseLimit = purchaseLimit;
    }
}
