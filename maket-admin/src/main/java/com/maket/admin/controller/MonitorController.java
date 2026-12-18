package com.maket.admin.controller;

import com.maket.common.monitor.MetricsCollector;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 监控控制器
 */
@Tag(name = "系统监控")
@RestController
@RequestMapping("/monitor")
@RequiredArgsConstructor
public class MonitorController {

    private final MetricsCollector metricsCollector;

    @ModelAttribute
    public void requireAdmin() {
        UserContext.requireAdmin();
    }

    @Operation(summary = "获取系统指标")
    @GetMapping("/metrics")
    public R<Map<String, Object>> getMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("timestamp", System.currentTimeMillis());
        metrics.put("metrics", metricsCollector.getMetrics());
        return R.ok(metrics);
    }

    @Operation(summary = "重置指标")
    @PostMapping("/metrics/reset")
    public R<Map<String, Object>> resetMetrics() {
        metricsCollector.reset();
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "指标已重置");
        return R.ok(result);
    }

    @Operation(summary = "健康检查")
    @GetMapping("/health")
    public R<Map<String, Object>> healthCheck() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "UP");
        status.put("timestamp", System.currentTimeMillis());
        status.put("service", "maket-admin");
        return R.ok(status);
    }
}