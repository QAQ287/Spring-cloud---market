package com.maket.admin.feign;

import com.maket.admin.feign.fallback.OrderFeignFallback;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 订单服务Feign客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-order", fallbackFactory = OrderFeignFallback.class)
public interface OrderFeign {

    @GetMapping("/order/stats/total")
    R<Long> getTotalOrders();

    @GetMapping("/order/stats/today")
    R<Map<String, Object>> getTodayOrderStats();

    @GetMapping("/order/stats/revenue")
    R<Map<String, Object>> getRevenueStats();

    /** 全平台近N天每日订单与营收趋势（供运营大盘） */
    @GetMapping("/order/stats/platform-trend")
    R<Map<String, Object>> getPlatformSalesTrend(@RequestParam("days") int days);

    /** 全平台支付方式分布（供运营大盘） */
    @GetMapping("/order/stats/pay-type-dist")
    R<List<Map<String, Object>>> getPayTypeDistribution();
}