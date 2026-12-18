package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_freight_template")
public class FreightTemplate extends BaseEntity {

    private String name;
    private BigDecimal fee;
    private Integer status;
}
