package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 分销活动
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_distribution_activity")
public class DistributionActivity extends BaseEntity {

    private String activityName;
    private Long productId;
    private BigDecimal basePrice; // 商品原价
    private BigDecimal distributionPrice; // 分销价格
    private BigDecimal commissionRate; // 佣金比例
    private Integer minLevel; // 最低分销等级
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status; // 0禁用 1启用
    private String remark;

    // ===== 前端字段映射（不入库） =====

    /** 前端name → activityName */
    @TableField(exist = false)
    private String name;

    public void setName(String name) {
        this.name = name;
        if (name != null) this.activityName = name;
    }

    public String getName() {
        return this.activityName != null ? this.activityName : this.name;
    }

    /** 前端description → remark */
    @TableField(exist = false)
    private String description;

    public void setDescription(String description) {
        this.description = description;
        if (description != null) this.remark = description;
    }

    public String getDescription() {
        return this.remark != null ? this.remark : this.description;
    }
}