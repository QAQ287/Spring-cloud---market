package com.maket.user.controller;

import com.maket.user.dto.BehaviorRecordDTO;
import com.maket.user.service.UserBehaviorService;
import com.maket.user.vo.BrowseHistoryVO;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户行为控制器
 */
@Tag(name = "用户行为分析")
@RestController
@RequestMapping("/behavior")
@RequiredArgsConstructor
public class BehaviorController {

    private final UserBehaviorService behaviorService;

    @Operation(summary = "记录用户行为")
    @PostMapping("/record")
    public R<Void> recordBehavior(@RequestBody BehaviorRecordDTO dto, HttpServletRequest request) {
        Long userId = UserContext.requireUserId();
        String ip = getClientIp(request);
        String userAgent = request.getHeader("User-Agent");
        behaviorService.recordBehavior(userId, dto, ip, userAgent);
        return R.ok();
    }

    @Operation(summary = "获取行为统计")
    @GetMapping("/stats")
    public R<Map<String, Object>> getBehaviorStats(@RequestParam(value = "days", defaultValue = "7") int days) {
        return R.ok(behaviorService.getBehaviorStats(days));
    }

    @Operation(summary = "获取用户行为画像")
    @GetMapping("/profile/{userId}")
    public R<Map<String, Object>> getUserProfile(@PathVariable("userId") Long userId) {
        return R.ok(behaviorService.getUserProfile(userId));
    }

    @Operation(summary = "获取今日流量")
    @GetMapping("/today-traffic")
    public R<Map<String, Object>> getTodayTraffic() {
        return R.ok(behaviorService.getTodayTraffic());
    }

    // ==================== 浏览历史接口 ====================

    @Operation(summary = "获取浏览历史")
    @GetMapping("/history")
    public R<PageResult<BrowseHistoryVO>> getBrowseHistory(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size) {
        Long userId = UserContext.requireUserId();
        return R.ok(behaviorService.getBrowseHistory(userId, page, size));
    }

    @Operation(summary = "删除单条浏览记录")
    @DeleteMapping("/history/{id}")
    public R<Void> deleteBrowseHistoryItem(@PathVariable Long id) {
        Long userId = UserContext.requireUserId();
        behaviorService.deleteBrowseHistoryItem(userId, id);
        return R.ok();
    }

    @Operation(summary = "清空浏览历史")
    @DeleteMapping("/history")
    public R<Void> clearBrowseHistory() {
        Long userId = UserContext.requireUserId();
        behaviorService.clearBrowseHistory(userId);
        return R.ok();
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多个代理时取第一个IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}