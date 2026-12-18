package com.maket.order.feign;

import com.maket.common.result.R;
import com.maket.order.feign.fallback.PayFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@FeignClient(name = "maket-pay", fallbackFactory = PayFeignFallback.class)
public interface PayFeign {

    @PostMapping("/pay/refund")
    R<Void> refund(@RequestParam("orderSn") String orderSn,
                   @RequestParam("refundAmount") BigDecimal refundAmount,
                   @RequestParam("reason") String reason);
}
