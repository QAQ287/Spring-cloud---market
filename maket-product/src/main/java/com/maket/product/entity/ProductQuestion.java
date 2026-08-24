package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品问答实体
 */
@Data
@TableName("t_product_question")
public class ProductQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long spuId; // 商品ID
    private Long skuId; // SKU ID
    private Long userId; // 用户ID
    private String userName; // 用户名称（匿名时显示昵称）
    private String content; // 问题内容
    private String images; // 图片（JSON数组）
    private Integer status; // 状态：0-待审核, 1-已发布, 2-已回答, 3-已关闭
    private Integer type; // 类型：0-商品咨询, 1-使用问题, 2-售后问题
    private Integer anonymous; // 是否匿名：0-否, 1-是
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}