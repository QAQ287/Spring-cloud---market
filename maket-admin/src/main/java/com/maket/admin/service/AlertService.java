package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.admin.entity.AlertRecord;
import com.maket.admin.entity.AlertRule;
import com.maket.admin.mapper.AlertRecordMapper;
import com.maket.admin.mapper.AlertRuleMapper;
import com.maket.common.result.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 告警服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRuleMapper ruleMapper;
    private final AlertRecordMapper recordMapper;
    private final Optional<JavaMailSender> mailSender;

    // ==================== 告警规则管理 ====================

    /**
     * 添加告警规则
     */
    public void addAlertRule(AlertRule rule) {
        rule.setStatus(1);
        ruleMapper.insert(rule);
        log.info("添加告警规则: {}", rule.getRuleName());
    }

    /**
     * 更新告警规则
     */
    public void updateAlertRule(AlertRule rule) {
        ruleMapper.updateById(rule);
        log.info("更新告警规则: {}", rule.getRuleName());
    }

    /**
     * 删除告警规则
     */
    public void deleteAlertRule(Long id) {
        ruleMapper.deleteById(id);
        log.info("删除告警规则: {}", id);
    }

    /**
     * 获取告警规则列表
     */
    public PageResult<AlertRule> getAlertRuleList(int page, int size) {
        Page<AlertRule> pageObj = new Page<>(page, size);
        Page<AlertRule> result = ruleMapper.selectPage(pageObj, null);
        return PageResult.of(result);
    }

    /**
     * 获取启用的告警规则
     */
    public List<AlertRule> getActiveRules() {
        return ruleMapper.selectList(new LambdaQueryWrapper<AlertRule>().eq(AlertRule::getStatus, 1));
    }

    // ==================== 告警触发与处理 ====================

    /**
     * 检查指标并触发告警
     */
    public void checkAndTriggerAlert(String metricName, double currentValue) {
        List<AlertRule> rules = ruleMapper.selectList(
                new LambdaQueryWrapper<AlertRule>()
                        .eq(AlertRule::getStatus, 1)
                        .eq(AlertRule::getMetricName, metricName));

        for (AlertRule rule : rules) {
            if (evaluateCondition(currentValue, rule.getCondition(), rule.getThreshold())) {
                // 检查是否已经触发且未恢复
                AlertRecord existingRecord = recordMapper.selectOne(
                        new LambdaQueryWrapper<AlertRecord>()
                                .eq(AlertRecord::getRuleId, rule.getId())
                                .eq(AlertRecord::getStatus, 0));

                if (existingRecord == null) {
                    triggerAlert(rule, currentValue);
                }
            } else {
                // 检查是否需要恢复告警
                AlertRecord existingRecord = recordMapper.selectOne(
                        new LambdaQueryWrapper<AlertRecord>()
                                .eq(AlertRecord::getRuleId, rule.getId())
                                .eq(AlertRecord::getStatus, 0));

                if (existingRecord != null) {
                    resolveAlert(existingRecord.getId());
                }
            }
        }
    }

    /**
     * 触发告警
     */
    private void triggerAlert(AlertRule rule, double currentValue) {
        AlertRecord record = new AlertRecord();
        record.setRuleId(rule.getId());
        record.setRuleName(rule.getRuleName());
        record.setMetricName(rule.getMetricName());
        record.setCurrentValue(currentValue);
        record.setThreshold(rule.getThreshold());
        record.setCondition(rule.getCondition());
        record.setSeverity(rule.getSeverity());
        record.setMessage(buildAlertMessage(rule, currentValue));
        record.setStatus(0);
        record.setTriggerTime(LocalDateTime.now());
        recordMapper.insert(record);

        // 发送通知
        sendNotification(record);

        log.warn("告警触发: {} - {}", rule.getRuleName(), record.getMessage());
    }

    /**
     * 恢复告警
     */
    public void resolveAlert(Long recordId) {
        AlertRecord record = recordMapper.selectById(recordId);
        if (record != null) {
            record.setStatus(2);
            record.setResolveTime(LocalDateTime.now());
            recordMapper.updateById(record);
            log.info("告警恢复: {}", record.getRuleName());
        }
    }

    /**
     * 处理告警
     */
    public void handleAlert(Long recordId, String handler, String remark) {
        AlertRecord record = recordMapper.selectById(recordId);
        if (record != null) {
            record.setStatus(1);
            record.setHandler(handler);
            record.setRemark(remark);
            recordMapper.updateById(record);
            log.info("告警已处理: {}", record.getRuleName());
        }
    }

    /**
     * 获取告警记录列表
     */
    public PageResult<AlertRecord> getAlertRecordList(int page, int size, Integer status) {
        Page<AlertRecord> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<AlertRecord> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(AlertRecord::getStatus, status);
        }
        wrapper.orderByDesc(AlertRecord::getTriggerTime);
        Page<AlertRecord> result = recordMapper.selectPage(pageObj, wrapper);
        return PageResult.of(result);
    }

    // ==================== 通知服务 ====================

    /**
     * 发送告警通知
     */
    @Async
    public void sendNotification(AlertRecord record) {
        AlertRule rule = ruleMapper.selectById(record.getRuleId());
        if (rule == null) return;

        String channels = rule.getNotificationChannels();
        String receivers = rule.getReceivers();

        if (channels.contains("email") && receivers != null && !receivers.isEmpty()) {
            sendEmailNotification(receivers.split(","), record);
        }
    }

    /**
     * 发送邮件通知
     */
    private void sendEmailNotification(String[] receivers, AlertRecord record) {
        if (mailSender.isEmpty()) {
            log.warn("JavaMailSender not configured, skipping email notification");
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("alerts@maket.com");
            message.setTo(receivers);
            message.setSubject(String.format("[告警] %s", record.getRuleName()));
            message.setText(record.getMessage());
            mailSender.get().send(message);
            log.info("告警邮件已发送: {}", receivers);
        } catch (Exception e) {
            log.error("发送告警邮件失败", e);
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 评估条件
     */
    private boolean evaluateCondition(double currentValue, String condition, Double threshold) {
        if (threshold == null) return false;
        return switch (condition) {
            case "gt" -> currentValue > threshold;
            case "lt" -> currentValue < threshold;
            case "ge" -> currentValue >= threshold;
            case "le" -> currentValue <= threshold;
            default -> false;
        };
    }

    /**
     * 构建告警消息
     */
    private String buildAlertMessage(AlertRule rule, double currentValue) {
        return String.format("【%s】\n" +
                        "指标: %s\n" +
                        "当前值: %.2f\n" +
                        "阈值: %.2f (%s)\n" +
                        "描述: %s\n" +
                        "时间: %s",
                getSeverityText(rule.getSeverity()),
                rule.getMetricName(),
                currentValue,
                rule.getThreshold(),
                rule.getCondition(),
                rule.getDescription(),
                LocalDateTime.now());
    }

    /**
     * 获取严重级别文本
     */
    private String getSeverityText(Integer severity) {
        return switch (severity) {
            case 1 -> "警告";
            case 2 -> "严重";
            case 3 -> "紧急";
            default -> "未知";
        };
    }
}