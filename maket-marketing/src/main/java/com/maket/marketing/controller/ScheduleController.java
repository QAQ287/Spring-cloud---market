package com.maket.marketing.controller;

import com.maket.common.utils.UserContext;
import com.maket.marketing.entity.ActivitySchedule;
import com.maket.marketing.service.ScheduleService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 活动排期控制器
 */
@Tag(name = "活动排期管理")
@RestController
@RequestMapping("/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @ModelAttribute
    public void requireMerchant() {
        UserContext.requireMerchantOrAdmin();
    }

    @Operation(summary = "创建排期")
    @PostMapping("/create")
    public R<Void> createSchedule(@RequestBody ActivitySchedule schedule) {
        scheduleService.createSchedule(schedule);
        return R.ok();
    }

    @Operation(summary = "更新排期")
    @PutMapping("/update")
    public R<Void> updateSchedule(@RequestBody ActivitySchedule schedule) {
        scheduleService.updateSchedule(schedule);
        return R.ok();
    }

    @Operation(summary = "发布排期")
    @PostMapping("/publish/{id}")
    public R<Void> publishSchedule(@PathVariable("id") Long id) {
        scheduleService.publishSchedule(id);
        return R.ok();
    }

    @Operation(summary = "取消排期")
    @PostMapping("/cancel/{id}")
    public R<Void> cancelSchedule(@PathVariable("id") Long id) {
        scheduleService.cancelSchedule(id);
        return R.ok();
    }

    @Operation(summary = "获取进行中的活动")
    @GetMapping("/active")
    public R<List<ActivitySchedule>> getActiveSchedules() {
        return R.ok(scheduleService.getActiveSchedules());
    }

    @Operation(summary = "获取即将开始的活动")
    @GetMapping("/upcoming")
    public R<List<ActivitySchedule>> getUpcomingSchedules() {
        return R.ok(scheduleService.getUpcomingSchedules());
    }

    @Operation(summary = "获取排期详情")
    @GetMapping("/{id}")
    public R<ActivitySchedule> getScheduleById(@PathVariable("id") Long id) {
        return R.ok(scheduleService.getScheduleById(id));
    }
}