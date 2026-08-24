package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 告警记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_alert_record")
public class AlertRecord extends BaseEntity {

    private Long ruleId; // 规则ID
    private String ruleName; // 规则名称
    private String metricName; // 指标名称
    private Double currentValue; // 当前值
    private Double threshold; // 阈值
    private String condition; // 触发条件
    private Integer severity; // 严重级别
    private String message; // 告警消息
    private Integer status; // 状态 0待处理 1已处理 2已恢复
    private LocalDateTime triggerTime; // 触发时间
    private LocalDateTime resolveTime; // 恢复时间
    private String handler; // 处理人
    private String remark; // 处理备注
}