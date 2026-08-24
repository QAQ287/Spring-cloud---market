package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 套餐包含商品
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_combo_product")
public class ComboProduct extends BaseEntity {

    private Long comboId; // 套餐活动ID
    private Long productId; // 商品ID
    private Long skuId; // SKU ID（可选）
    private Integer quantity; // 数量
    private Integer sortOrder; // 排序
}