package com.maket.order.feign;

import com.maket.common.result.R;
import com.maket.order.feign.fallback.PointsFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

/**
 * 用户服务 Feign 客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-user", fallbackFactory = PointsFeignFallback.class)
public interface PointsFeign {

    @PostMapping("/points/reward")
    R<Void> rewardPoints(@RequestParam("userId") Long userId,
                         @RequestParam("orderId") Long orderId,
                         @RequestParam("orderAmount") BigDecimal orderAmount);
}
