package com.maket.order.feign.fallback;

import com.maket.common.result.R;
import com.maket.order.feign.PayFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
public class PayFeignFallback implements FallbackFactory<PayFeign> {

    @Override
    public PayFeign create(Throwable cause) {
        log.error("[FeignFallback] PayFeign 调用失败: {}", cause.getMessage());
        return (orderSn, refundAmount, reason) -> R.fail(503, "支付服务不可用，退款失败");
    }
}
