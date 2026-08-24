package com.maket.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 城市实体
 */
@Data
@TableName("t_region_city")
public class RegionCity {

    private Long id;

    /**
     * 城市编码
     */
    private String code;

    /**
     * 城市名称
     */
    private String name;

    /**
     * 省份编码
     */
    private String provinceCode;
}
