package com.maket.admin.feign;

import com.maket.admin.feign.fallback.BehaviorFeignFallback;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * 用户行为服务 Feign 客户端
 * 调用 maket-user 的行为分析接口获取真实流量和用户行为数据
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-user", contextId = "behaviorFeign", fallbackFactory = BehaviorFeignFallback.class)
public interface BehaviorFeign {

    /** 获取今日实时流量 */
    @GetMapping("/behavior/today-traffic")
    R<Map<String, Object>> getTodayTraffic();

    /** 获取N天行为统计（含PV/UV/每日趋势/热门商品） */
    @GetMapping("/behavior/stats")
    R<Map<String, Object>> getBehaviorStats(@RequestParam("days") int days);
}
