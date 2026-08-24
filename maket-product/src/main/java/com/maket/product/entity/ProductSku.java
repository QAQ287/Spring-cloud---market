package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 商品SKU实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product_sku")
public class ProductSku extends BaseEntity {

    private Long spuId;
    private String skuCode; // SKU编码
    private String specValues; // 规格值JSON {"颜色":"红色","尺码":"XL"}
    private BigDecimal price; // 销售价格
    private BigDecimal costPrice; // 成本价
    private Integer stock; // 库存
    private Integer lockStock; // 锁定库存（下单未支付）
    private Integer sales; // 销量
    private String image;
    private String barcode; // 条形码
    private BigDecimal weight; // 重量kg
    private BigDecimal volume; // 体积cm³
    private Integer status; // 0禁用 1启用

    @Version
    private Integer version; // 乐观锁

    /**
     * 前端使用的规格名称（由控制器映射到specValues）
     */
    @TableField(exist = false)
    private String specName;

    /**
     * 前端使用的锁定库存（由控制器映射到lockStock）
     */
    @TableField(exist = false)
    private Integer lockedStock;
}
