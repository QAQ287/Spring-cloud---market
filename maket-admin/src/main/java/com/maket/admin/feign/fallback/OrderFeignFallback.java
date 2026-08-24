package com.maket.admin.feign.fallback;

import com.maket.admin.feign.OrderFeign;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 订单服务 Feign 熔断降级工厂（运营大盘订单统计）
 * <p>
 * 触发场景：maket-order 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：统计查询返回失败提示，由前端展示降级占位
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
            public R<Map<String, Object>> getPlatformSalesTrend(int days) {
                log.warn("[FeignFallback] getPlatformSalesTrend 降级 days={}", days);
                return R.fail(503, "订单服务不可用，平台趋势查询失败");
            }

            @Override
            public R<List<Map<String, Object>>> getPayTypeDistribution() {
                log.warn("[FeignFallback] getPayTypeDistribution 降级");
                return R.fail(503, "订单服务不可用，支付方式分布查询失败");
            }
        };
    }
}
