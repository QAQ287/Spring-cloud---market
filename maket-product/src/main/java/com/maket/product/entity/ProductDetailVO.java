package com.maket.product.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 商品详情 VO（编辑回显用）
 * <p>
 * 继承 ProductSpu 并补充前端编辑页所需的 skuList 和 totalStock，
 * 解决 getProductDetail 只返回 SPU 字段导致前端编辑页无法回显 SKU 数据的问题。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductDetailVO extends ProductSpu {

    /** SKU 列表（前端编辑页回显） */
    private List<ProductSku> skuList;

    /** 总库存（SKU stock 汇总，前端库存展示） */
    private Integer totalStock;

    /** 规格模板名称（前端规格参数编辑回显） */
    private String specParams;
}
