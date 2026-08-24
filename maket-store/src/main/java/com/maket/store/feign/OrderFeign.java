package com.maket.store.feign;

import com.maket.common.result.R;
import com.maket.store.feign.fallback.OrderFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 订单服务 Feign 客户端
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

    /**
     * 按店铺+时间区间汇总订单数据（供账单生成使用）
     */
    @GetMapping("/order/stats/store-summary")
    R<Map<String, Object>> getStoreSummaryByDateRange(
            @RequestParam("storeId") Long storeId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime);

    /**
     * 今日访客统计（基于今日下单独立用户数）
     */
    @GetMapping("/order/stats/visitors")
    R<Map<String, Object>> getTodayVisitorStats(@RequestParam(value = "storeId", required = false) Long storeId);

    /**
     * 商家仪表盘：近N天每日销量与营收
     */
    @GetMapping("/order/stats/sales-trend")
    R<Map<String, Object>> getStoreSalesTrend(@RequestParam("storeId") Long storeId,
                                              @RequestParam("days") Integer days);

    /**
     * 商家仪表盘：订单状态分布
     */
    @GetMapping("/order/stats/order-status-dist")
    R<List<Map<String, Object>>> getStoreOrderStatusDist(@RequestParam("storeId") Long storeId);

    /**
     * 按店铺统计总订单数与总营收
     */
    @GetMapping("/order/stats/store-revenue")
    R<Map<String, Object>> getStoreRevenueStats(@RequestParam("storeId") Long storeId);
}
