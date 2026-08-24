package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 商品分类实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product_category")
public class ProductCategory extends BaseEntity {

    private Long parentId; // 父分类ID
    private String name;
    private String icon;
    private Integer level; // 层级 1/2/3
    private Integer sort;
    private Integer status; // 0隐藏 1显示
    private Integer isRecommend; // 是否推荐到首页

    @TableField(exist = false)
    private List<ProductCategory> children;
}
