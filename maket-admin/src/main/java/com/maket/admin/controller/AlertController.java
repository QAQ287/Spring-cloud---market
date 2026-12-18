package com.maket.admin.controller;

import com.maket.admin.entity.AlertRecord;
import com.maket.admin.entity.AlertRule;
import com.maket.admin.service.AlertService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 告警控制器
 */
@Tag(name = "告警管理")
@RestController
@RequestMapping("/alert")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @ModelAttribute
    public void requireAdmin() {
        UserContext.requireAdmin();
    }

    // ==================== 告警规则管理 ====================

    @Operation(summary = "添加告警规则")
    @PostMapping("/rule")
    public R<Void> addAlertRule(@RequestBody AlertRule rule) {
        alertService.addAlertRule(rule);
        return R.ok();
    }

    @Operation(summary = "更新告警规则")
    @PutMapping("/rule")
    public R<Void> updateAlertRule(@RequestBody AlertRule rule) {
        alertService.updateAlertRule(rule);
        return R.ok();
    }

    @Operation(summary = "删除告警规则")
    @DeleteMapping("/rule/{id}")
    public R<Void> deleteAlertRule(@PathVariable("id") Long id) {
        alertService.deleteAlertRule(id);
        return R.ok();
    }

    @Operation(summary = "获取告警规则列表")
    @GetMapping("/rule/list")
    public R<PageResult<AlertRule>> getAlertRuleList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return R.ok(alertService.getAlertRuleList(page, size));
    }

    // ==================== 告警记录管理 ====================

    @Operation(summary = "获取告警记录列表")
    @GetMapping("/record/list")
    public R<PageResult<AlertRecord>> getAlertRecordList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "status", required = false) Integer status) {
        return R.ok(alertService.getAlertRecordList(page, size, status));
    }

    @Operation(summary = "处理告警")
    @PostMapping("/record/{recordId}/handle")
    public R<Void> handleAlert(
            @PathVariable("recordId") Long recordId,
            @RequestParam("handler") String handler,
            @RequestParam(value = "remark", required = false) String remark) {
        alertService.handleAlert(recordId, handler, remark);
        return R.ok();
    }

    @Operation(summary = "恢复告警")
    @PostMapping("/record/{recordId}/resolve")
    public R<Void> resolveAlert(@PathVariable("recordId") Long recordId) {
        alertService.resolveAlert(recordId);
        return R.ok();
    }

    // ==================== 手动触发告警测试 ====================

    @Operation(summary = "测试告警")
    @PostMapping("/test")
    public R<Void> testAlert(
            @RequestParam("metricName") String metricName,
            @RequestParam("value") double value) {
        alertService.checkAndTriggerAlert(metricName, value);
        return R.ok();
    }
}