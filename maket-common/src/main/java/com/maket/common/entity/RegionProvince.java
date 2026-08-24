package com.maket.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 省份实体
 */
@Data
@TableName("t_region_province")
public class RegionProvince {

    private Long id;

    /**
     * 省份编码
     */
    private String code;

    /**
     * 省份名称
     */
    private String name;
}
