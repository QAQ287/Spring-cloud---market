package com.maket.marketing.feign.fallback;

import com.maket.common.result.R;
import com.maket.marketing.feign.OrderFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Slf4j
@Component
public class OrderFeignFallback implements FallbackFactory<OrderFeign> {

    @Override
    public OrderFeign create(Throwable cause) {
        log.error("[FeignFallback] OrderFeign 调用失败: {}", cause.getMessage());
        return new OrderFeign() {
            @Override
            public R<Map<String, Object>> createPresaleDeposit(Long activityId, Long productId, BigDecimal deposit, String productName) {
                return R.fail(503, "订单服务不可用，预售订单创建失败");
            }

            @Override
            public R<Void> openFinalPayment(Long orderId, Long activityId, BigDecimal finalAmount) {
                return R.fail(503, "订单服务不可用，尾款支付未打开");
            }
        };
    }
}
