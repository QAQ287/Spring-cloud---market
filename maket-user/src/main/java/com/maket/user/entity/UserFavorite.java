package com.maket.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;

/**
 * 用户收藏实体
 */
@TableName("t_user_favorite")
public class UserFavorite extends BaseEntity {

    private Long userId;
    private Long productId;
    private Long storeId;
    private String productName;
    private String productImage;
    private java.math.BigDecimal productPrice;
    private Integer type; // 0商品 1店铺

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getStoreId() {
        return storeId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductImage() {
        return productImage;
    }

    public void setProductImage(String productImage) {
        this.productImage = productImage;
    }

    public java.math.BigDecimal getProductPrice() {
        return productPrice;
    }

    public void setProductPrice(java.math.BigDecimal productPrice) {
        this.productPrice = productPrice;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }
}
