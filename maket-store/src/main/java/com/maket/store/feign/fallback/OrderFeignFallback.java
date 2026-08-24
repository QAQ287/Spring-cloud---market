package com.maket.store.feign.fallback;

import com.maket.common.result.R;
import com.maket.store.feign.OrderFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单服务 Feign 熔断降级工厂（商家仪表盘统计链路）
 * <p>
 * 触发场景：maket-order 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：统计查询返回空数据，避免仪表盘空白
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class OrderFeignFallback implements FallbackFactory<OrderFeign> {

    @Override
    public OrderFeign create(Throwable cause) {
        log.error("[FeignFallback] OrderFeign 调用失败，触发降级: {}", cause.getMessage());
        return new OrderFeign() {
            @Override
            public R<Long> getTotalOrders() {
                log.warn("[FeignFallback] getTotalOrders 降级");
                return R.fail(503, "订单服务不可用，订单总数查询失败");
            }

            @Override
            public R<Map<String, Object>> getTodayOrderStats() {
                log.warn("[FeignFallback] getTodayOrderStats 降级");
                return R.fail(503, "订单服务不可用，今日订单统计失败");
            }

            @Override
            public R<Map<String, Object>> getRevenueStats() {
                log.warn("[FeignFallback] getRevenueStats 降级");
                return R.fail(503, "订单服务不可用，营收统计失败");
            }

            @Override
            public R<Map<String, Object>> getStoreSummaryByDateRange(Long storeId, String startTime, String endTime) {
                log.warn("[FeignFallback] getStoreSummaryByDateRange 降级 storeId={}", storeId);
                return R.fail(503, "订单服务不可用，账单汇总失败");
            }

            @Override
            public R<Map<String, Object>> getTodayVisitorStats(Long storeId) {
                log.warn("[FeignFallback] getTodayVisitorStats 降级 storeId={}", storeId);
                return R.fail(503, "订单服务不可用，访客统计失败");
            }

            @Override
            public R<Map<String, Object>> getStoreSalesTrend(Long storeId, Integer days) {
                log.warn("[FeignFallback] getStoreSalesTrend 降级 storeId={}", storeId);
                return R.fail(503, "订单服务不可用，销量趋势查询失败");
            }

            @Override
            public R<List<Map<String, Object>>> getStoreOrderStatusDist(Long storeId) {
                log.warn("[FeignFallback] getStoreOrderStatusDist 降级 storeId={}", storeId);
                return R.fail(503, "订单服务不可用，订单状态分布查询失败");
            }

            @Override
            public R<Map<String, Object>> getStoreRevenueStats(Long storeId) {
                log.warn("[FeignFallback] getStoreRevenueStats 降级 storeId={}", storeId);
                return R.fail(503, "订单服务不可用，店铺营收统计失败");
            }
        };
    }
}
