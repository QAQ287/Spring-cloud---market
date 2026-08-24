package com.maket.user.controller;

import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import com.maket.user.entity.UserLevelConfig;
import com.maket.user.entity.UserPointsLog;
import com.maket.user.service.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 积分控制器
 */
@Tag(name = "积分管理")
@RestController
@RequestMapping("/points")
@RequiredArgsConstructor
public class PointsController {

    private final PointsService pointsService;

    @Operation(summary = "用户签到")
    @PostMapping("/sign")
    public R<Integer> signIn() {
        Long userId = UserContext.requireUserId();
        return R.ok(pointsService.signIn(userId));
    }

    @Operation(summary = "获取用户积分")
    @GetMapping("/balance")
    public R<Integer> getPointsBalance() {
        Long userId = UserContext.requireUserId();
        return R.ok(pointsService.getUserPoints(userId));
    }

    @Operation(summary = "获取积分记录")
    @GetMapping("/log")
    public R<PageResult<UserPointsLog>> getPointsLog(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        Long userId = UserContext.requireUserId();
        return R.ok(pointsService.getPointsLog(userId, page, size));
    }

    @Operation(summary = "获取当前等级")
    @GetMapping("/level")
    public R<UserLevelConfig> getCurrentLevel() {
        Long userId = UserContext.requireUserId();
        Integer points = pointsService.getUserPoints(userId);
        return R.ok(pointsService.getCurrentLevel(points));
    }

    @Operation(summary = "获取所有等级配置")
    @GetMapping("/levels")
    public R<List<UserLevelConfig>> getAllLevels() {
        return R.ok(pointsService.getAllLevels());
    }

    @Operation(summary = "获取积分和等级信息")
    @GetMapping("/info")
    public R<Map<String, Object>> getPointsInfo() {
        Long userId = UserContext.requireUserId();
        Map<String, Object> info = new HashMap<>();
        
        Integer points = pointsService.getUserPoints(userId);
        info.put("points", points);
        
        UserLevelConfig level = pointsService.getCurrentLevel(points);
        info.put("level", level);
        
        return R.ok(info);
    }

    // ==================== 内部调用接口（Feign） ====================

    @Operation(summary = "订单完成奖励积分")
    @PostMapping("/reward")
    public R<Void> rewardPointsForOrder(
            @RequestParam("userId") Long userId,
            @RequestParam("orderId") Long orderId,
            @RequestParam("orderAmount") java.math.BigDecimal orderAmount) {
        pointsService.rewardPointsForOrder(userId, orderId, orderAmount);
        return R.ok();
    }
}