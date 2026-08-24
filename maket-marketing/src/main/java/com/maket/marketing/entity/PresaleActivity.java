package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 预售活动
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_presale_activity")
public class PresaleActivity extends BaseEntity {

    private String activityName;
    private Long productId;
    private BigDecimal presalePrice; // 预售价格
    private BigDecimal depositAmount; // 定金金额
    private BigDecimal finalPaymentAmount; // 尾款金额
    private LocalDateTime presaleStartTime; // 预售开始时间
    private LocalDateTime presaleEndTime; // 预售结束时间
    private LocalDateTime finalPaymentStartTime; // 尾款支付开始时间
    private LocalDateTime finalPaymentEndTime; // 尾款支付结束时间
    private Integer status; // 0禁用 1启用
    private Integer totalStock; // 预售库存
    private Integer soldCount; // 已售数量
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