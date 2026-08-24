package com.maket.admin.controller;

import com.maket.admin.entity.MarketingEffect;
import com.maket.admin.entity.TrafficStatistics;
import com.maket.admin.entity.UserProfile;
import com.maket.admin.service.AnalysisService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 数据分析控制器
 */
@Tag(name = "数据分析")
@RestController
@RequestMapping("/admin/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;

    // ==================== 用户画像分析 ====================

    @Operation(summary = "用户画像列表")
    @GetMapping("/user/profile/list")
    public R<PageResult<UserProfile>> getUserProfileList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestParam(value = "region", required = false) String region) {
        return R.ok(analysisService.getUserProfileList(page, size, userId, region));
    }

    @Operation(summary = "用户画像详情")
    @GetMapping("/user/profile/{userId}")
    public R<UserProfile> getUserProfile(@PathVariable("userId") Long userId) {
        return R.ok(analysisService.getUserProfile(userId));
    }

    @Operation(summary = "用户画像概览")
    @GetMapping("/user/profile/overview")
    public R<Map<String, Object>> getUserProfileOverview() {
        return R.ok(analysisService.getUserProfileOverview());
    }

    @Operation(summary = "用户消费分析")
    @GetMapping("/user/consumption")
    public R<Map<String, Object>> getUserConsumptionAnalysis() {
        return R.ok(analysisService.getUserConsumptionAnalysis());
    }

    // ==================== 流量分析 ====================

    @Operation(summary = "流量概览")
    @GetMapping("/traffic/overview")
    public R<Map<String, Object>> getTrafficOverview(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(analysisService.getTrafficOverview(startDate, endDate));
    }

    @Operation(summary = "渠道流量分析")
    @GetMapping("/traffic/channel")
    public R<List<TrafficStatistics>> getChannelTrafficAnalysis(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(analysisService.getChannelTrafficAnalysis(startDate, endDate));
    }

    @Operation(summary = "设备流量分析")
    @GetMapping("/traffic/device")
    public R<List<TrafficStatistics>> getDeviceTrafficAnalysis(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(analysisService.getDeviceTrafficAnalysis(startDate, endDate));
    }

    // ==================== 营销效果统计 ====================

    @Operation(summary = "营销效果概览")
    @GetMapping("/marketing/overview")
    public R<Map<String, Object>> getMarketingEffectOverview(
            @RequestParam("startTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam("endTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        return R.ok(analysisService.getMarketingEffectOverview(startTime, endTime));
    }

    @Operation(summary = "营销活动ROI排行")
    @GetMapping("/marketing/roi")
    public R<List<MarketingEffect>> getTopROIActivities(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        return R.ok(analysisService.getTopROIActivities(limit));
    }

    @Operation(summary = "活动效果详情")
    @GetMapping("/marketing/activity/{activityId}")
    public R<MarketingEffect> getActivityEffect(@PathVariable("activityId") Long activityId) {
        return R.ok(analysisService.getActivityEffect(activityId));
    }
}