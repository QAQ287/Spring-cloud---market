package com.maket.common.monitor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 监控指标收集器
 */
@Component
public class MetricsCollector {

    private static final Logger log = LoggerFactory.getLogger(MetricsCollector.class);

    // 请求计数
    private final Map<String, AtomicLong> requestCount = new ConcurrentHashMap<>();
    // 请求耗时（毫秒）
    private final Map<String, AtomicLong> requestDuration = new ConcurrentHashMap<>();
    // 错误计数
    private final Map<String, AtomicLong> errorCount = new ConcurrentHashMap<>();
    // 成功计数
    private final Map<String, AtomicLong> successCount = new ConcurrentHashMap<>();

    /**
     * 记录请求开始
     */
    public void recordRequestStart(String endpoint) {
        requestCount.computeIfAbsent(endpoint, k -> new AtomicLong(0)).incrementAndGet();
    }

    /**
     * 记录请求结束
     */
    public void recordRequestEnd(String endpoint, long duration, boolean success) {
        requestDuration.computeIfAbsent(endpoint, k -> new AtomicLong(0)).addAndGet(duration);
        if (success) {
            successCount.computeIfAbsent(endpoint, k -> new AtomicLong(0)).incrementAndGet();
        } else {
            errorCount.computeIfAbsent(endpoint, k -> new AtomicLong(0)).incrementAndGet();
        }
    }

    /**
     * 获取指标统计
     */
    public Map<String, Object> getMetrics() {
        Map<String, Object> metrics = new ConcurrentHashMap<>();
        
        for (String endpoint : requestCount.keySet()) {
            Map<String, Object> endpointMetrics = new ConcurrentHashMap<>();
            long total = requestCount.get(endpoint).get();
            long errors = errorCount.getOrDefault(endpoint, new AtomicLong(0)).get();
            long success = successCount.getOrDefault(endpoint, new AtomicLong(0)).get();
            long duration = requestDuration.getOrDefault(endpoint, new AtomicLong(0)).get();
            
            endpointMetrics.put("totalRequests", total);
            endpointMetrics.put("successCount", success);
            endpointMetrics.put("errorCount", errors);
            endpointMetrics.put("errorRate", total > 0 ? (double) errors / total * 100 : 0);
            endpointMetrics.put("avgDuration", total > 0 ? (double) duration / total : 0);
            endpointMetrics.put("p95Duration", 0); // 简化实现
            
            metrics.put(endpoint, endpointMetrics);
        }
        
        return metrics;
    }

    /**
     * 重置指标
     */
    public void reset() {
        requestCount.clear();
        requestDuration.clear();
        errorCount.clear();
        successCount.clear();
        log.info("监控指标已重置");
    }
}