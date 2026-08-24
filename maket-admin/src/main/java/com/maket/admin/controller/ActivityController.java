package com.maket.admin.controller;

import com.maket.admin.service.ActivityService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 活动聚合管理控制器
 * 统一对外提供所有营销活动类型的聚合查询和创建能力
 */
@Tag(name = "活动管理")
@RestController
@RequestMapping("/admin/activity")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    @Operation(summary = "活动聚合列表")
    @GetMapping("/list")
    public R<PageResult<ActivityService.ActivityVO>> getActivityList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "status", required = false) String status) {
        return R.ok(activityService.getActivityList(page, size, keyword, type, status));
    }

    @Operation(summary = "创建活动（运营后台）")
    @PostMapping("/create")
    public R<?> createActivity(@RequestBody Map<String, Object> params) {
        String activityType = (String) params.get("activityType");
        return R.ok(activityService.createActivity(activityType, params));
    }

    @Operation(summary = "更新活动状态（启用/禁用/结束）")
    @PutMapping("/status/{id}")
    public R<Void> updateActivityStatus(
            @PathVariable Long id,
            @RequestParam String activityType,
            @RequestParam String status) {
        activityService.updateActivityStatus(id, activityType, status);
        return R.ok();
    }
}
