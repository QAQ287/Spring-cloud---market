package com.maket.cart.dto;

import lombok.Data;
import java.math.BigDecimal;

/**
 * 购物车项DTO
 */
@Data
public class CartItem {
    private Long skuId;
    private Long spuId;
    private String productName;
    private String skuSpec; // 规格
    private String image;
    private BigDecimal price;
    private Integer quantity;
    private Boolean selected; // 是否选中
    private Long storeId;
    private String storeName;
    private Integer stock; // 当前库存
    private Boolean isValid; // 是否有效（商品是否下架）
}
