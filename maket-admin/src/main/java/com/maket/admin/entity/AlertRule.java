package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 告警规则实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_alert_rule")
public class AlertRule extends BaseEntity {

    private String ruleName; // 规则名称
    private String metricName; // 指标名称
    private String condition; // 告警条件 (gt/lt/ge/le)
    private Double threshold; // 阈值
    private Integer duration; // 持续时间（秒）
    private Integer severity; // 严重级别 1-警告 2-严重 3-紧急
    private String description; // 告警描述
    private String notificationChannels; // 通知渠道（email/sms/wechat）
    private String receivers; // 接收人列表（逗号分隔）
    private Integer status; // 状态 0禁用 1启用
}