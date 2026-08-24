package com.maket.admin.feign;

import com.maket.admin.feign.fallback.UserFeignFallback;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 认证服务 Feign 客户端（用户统计 + 人口统计）
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-auth", contextId = "admin-userFeign", fallbackFactory = UserFeignFallback.class)
public interface UserFeign {

    @GetMapping("/auth/stats/total")
    R<Long> getTotalUsers();

    @GetMapping("/auth/stats/today")
    R<Long> getTodayNewUsers();

    /** 用户性别分布 */
    @GetMapping("/auth/stats/gender-distribution")
    R<List<Map<String, Object>>> getGenderDistribution();

    /** 用户等级分布 */
    @GetMapping("/auth/stats/level-distribution")
    R<List<Map<String, Object>>> getLevelDistribution();

    /** 近N天每日新增用户趋势（供运营大盘） */
    @GetMapping("/auth/stats/daily-trend")
    R<Map<String, Object>> getDailyNewUserTrend(@RequestParam("days") int days);

    /** 用户列表（供画像同步使用） */
    @GetMapping("/auth/user/list-all")
    R<List<Map<String, Object>>> getUserList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "500") int size);
}
