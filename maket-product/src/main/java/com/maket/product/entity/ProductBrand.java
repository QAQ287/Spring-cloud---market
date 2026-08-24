package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品品牌
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product_brand")
public class ProductBrand extends BaseEntity {
    private String name;
    private String logo;
    private String description;
    private Integer sort;
    private Integer status; // 0禁用 1启用
}
