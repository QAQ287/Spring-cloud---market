package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 流量统计实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_traffic_statistics")
public class TrafficStatistics extends BaseEntity {

    private LocalDate date; // 统计日期
    private Long pv; // 页面浏览量
    private Long uv; // 独立访客数
    private Long ip; // 独立IP数
    private Long newUserCount; // 新增用户数
    private Long bounceCount; // 跳出次数
    private Long pageViews; // 页面浏览次数
    private Long clickCount; // 点击次数
    private String channel; // 渠道（all表示全部）
    private String device; // 设备类型
}