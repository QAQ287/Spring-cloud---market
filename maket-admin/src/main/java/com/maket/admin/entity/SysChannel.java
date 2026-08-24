package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统渠道配置 - 市场推广渠道与流量来源的配置管理
 * 支持定义不同渠道标识、UTM参数、落地页、分佣规则、渠道追踪码
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_channel")
public class SysChannel extends BaseEntity {
    /** 渠道编码 */
    private String channelCode;
    /** 渠道名称 */
    private String channelName;
    /** 渠道类型(如 social/search/offline/live/miniapp/app/h5/pc) */
    private String channelType;
    /**
     * 渠道分组
     * platform=平台渠道(APP/小程序/H5/PC) marketing=推广渠道 payment=支付渠道
     */
    private String channelGroup;
    /** UTM来源标识(如 douyin/wechat/baidu) */
    private String utmSource;
    /** 专属落地页URL */
    private String landingPage;
    /** 分佣规则配置(JSON) {"rate":0.05, "minAmount":10, "settlePeriod":"monthly"} */
    private String commissionRule;
    /** 渠道追踪码 */
    private String trackingCode;
    /** 渠道说明 */
    private String description;
    /** 配置参数(JSON格式) */
    private String config;
    /** 状态 0禁用 1启用 */
    private Integer status;
}
