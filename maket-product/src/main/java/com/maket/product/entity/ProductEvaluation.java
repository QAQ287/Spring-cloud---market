package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品评价
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product_evaluation")
public class ProductEvaluation extends BaseEntity {

    private Long productId;
    private Long skuId;
    private Long userId;
    private String orderSn;
    private String nickname;
    private String avatar;
    private Integer rating; // 评分 1-5
    private String content;
    private String images; // 评价图片JSON
    private Integer isAnonymous; // 是否匿名
    private Integer status; // 0待审核 1已通过 2已拒绝
    private Long parentId; // 追评ID
    private Integer likes; // 点赞数

    // 商家回复
    private String replyContent;
    private java.time.LocalDateTime replyTime;
    // 申诉
    private String appealReason;
    private Integer appealStatus; // 0无申诉 1申诉中 2通过 3驳回
    // 店铺
    private Long storeId;

    // 非数据库字段：前端展示用
    @TableField(exist = false)
    private String productName;
    @TableField(exist = false)
    private String productImage;
}
