package com.maket.product.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 商品保存DTO
 *
 * 说明：前端创建/编辑商品时，请求体为扁平结构（SPU字段 + skuList数组 + totalStock）。
 * 后端 createProduct/updateProduct 原用 @RequestParam 接收 skuList，前端传 JSON body 拿不到，
 * 导致 SKU 和库存永远存不进库。本 DTO 继承 ProductSpu 并扩展 skuList，
 * 用 @RequestBody 一次性接收。
 *
 * totalStock：继承自 ProductSpu 的虚拟字段（@TableField(exist=false)）。
 * 当商家未配置多规格SKU时，用 totalStock 自动生成一个默认SKU，保证库存可存可调。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductSaveDTO extends ProductSpu {

    /** 前端传入的SKU列表 */
    private List<ProductSku> skuList;
}
