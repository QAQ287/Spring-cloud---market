package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 问答回复实体
 */
@Data
@TableName("t_product_answer")
public class ProductAnswer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long questionId; // 问题ID
    private Long userId; // 回复用户ID
    private String userName; // 回复用户名称
    private String content; // 回复内容
    private Integer type; // 类型：0-商家回复, 1-用户回复, 2-官方回复
    private Integer isAccepted; // 是否被采纳：0-否, 1-是
    private LocalDateTime createTime;
}