package com.maket.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动排期实体
 */
@Data
@TableName("t_activity_schedule")
public class ActivitySchedule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String activityName; // 活动名称
    private String activityType; // 活动类型：seckill(秒杀), coupon(优惠券), group(拼团), presale(预售), combo(套餐)
    private String activityCode; // 活动编码
    private Long activityId; // 关联活动ID
    private LocalDateTime startTime; // 开始时间
    private LocalDateTime endTime; // 结束时间
    private Integer status; // 状态：0-草稿, 1-待发布, 2-进行中, 3-已结束, 4-已取消
    private Integer priority; // 优先级（数字越小优先级越高）
    private String description; // 活动描述
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}