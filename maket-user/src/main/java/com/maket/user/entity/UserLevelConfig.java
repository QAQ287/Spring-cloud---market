package com.maket.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;

import java.math.BigDecimal;

/**
 * 会员等级配置
 */
@TableName("t_user_level_config")
public class UserLevelConfig extends BaseEntity {

    private Integer level; // 等级（1-10）
    private String levelName; // 等级名称
    private Integer minPoints; // 最低积分
    private Integer maxPoints; // 最高积分
    private BigDecimal discount; // 折扣（0.9表示9折）
    private Integer giftPoints; // 升级赠送积分
    private String privileges; // 特权描述（JSON格式）
    private Integer status; // 状态（0禁用 1启用）

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public String getLevelName() {
        return levelName;
    }

    public void setLevelName(String levelName) {
        this.levelName = levelName;
    }

    public Integer getMinPoints() {
        return minPoints;
    }

    public void setMinPoints(Integer minPoints) {
        this.minPoints = minPoints;
    }

    public Integer getMaxPoints() {
        return maxPoints;
    }

    public void setMaxPoints(Integer maxPoints) {
        this.maxPoints = maxPoints;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public void setDiscount(BigDecimal discount) {
        this.discount = discount;
    }

    public Integer getGiftPoints() {
        return giftPoints;
    }

    public void setGiftPoints(Integer giftPoints) {
        this.giftPoints = giftPoints;
    }

    public String getPrivileges() {
        return privileges;
    }

    public void setPrivileges(String privileges) {
        this.privileges = privileges;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
