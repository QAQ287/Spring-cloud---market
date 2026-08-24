package com.maket.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 区县实体
 */
@Data
@TableName("t_region_district")
public class RegionDistrict {

    private Long id;

    /**
     * 区县编码
     */
    private String code;

    /**
     * 区县名称
     */
    private String name;

    /**
     * 城市编码
     */
    private String cityCode;
}
