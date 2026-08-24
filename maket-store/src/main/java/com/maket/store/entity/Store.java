package com.maket.store.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 店铺实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_store")
public class Store extends BaseEntity {
    private String name;
    private String logo;
    private String description;
    private Long userId; // 店主用户ID
    private String contactName;
    private String contactPhone;
    private String businessLicense; // 营业执照
    private String province;
    private String city;
    private String district;
    private String address;
    private Integer status; // 0待审核 1正常 2禁用 3关闭
    private Integer score; // 店铺评分
    private Integer sales; // 总销量
    private Integer productCount; // 商品数
    private Integer serviceScore; // 服务评分
    private Integer logisticsScore; // 物流评分
    private Integer qualityScore; // 质量评分
}
