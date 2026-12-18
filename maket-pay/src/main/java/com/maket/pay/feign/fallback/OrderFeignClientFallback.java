package com.maket.pay.feign.fallback;

import com.maket.common.result.R;
import com.maket.pay.feign.OrderFeignClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 订单服务 Feign 熔断降级工厂（支付回调链路）
 * <p>
 * 触发场景：maket-order 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：支付回调失败，返回 503 由支付层重试或记入待补偿队列
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class OrderFeignClientFallback implements FallbackFactory<OrderFeignClient> {

    @Override
    public OrderFeignClient create(Throwable cause) {
        log.error("[FeignFallback] OrderFeignClient 调用失败，触发降级: {}", cause.getMessage());
        return new OrderFeignClient() {
            @Override
            public R<Void> payCallback(String orderSn, String paySn, Integer payType) {
                log.warn("[FeignFallback] payCallback 降级 orderSn={} paySn={} payType={}", orderSn, paySn, payType);
                return R.fail(503, "订单服务不可用，支付回调失败，请进入待补偿队列");
            }

            @Override
            public R<Map<String, Object>> getPayInfo(String orderSn) {
                log.warn("[FeignFallback] getPayInfo 降级 orderSn={}", orderSn);
                return R.fail(503, "订单服务不可用");
            }
        };
    }
}
