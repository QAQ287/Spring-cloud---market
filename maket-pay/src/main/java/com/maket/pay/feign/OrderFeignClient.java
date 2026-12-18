package com.maket.pay.feign;

import com.maket.common.result.R;
import com.maket.pay.feign.fallback.OrderFeignClientFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * 订单服务 Feign 客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(value = "maket-order", path = "/order", fallbackFactory = OrderFeignClientFallback.class)
public interface OrderFeignClient {

    @PostMapping("/pay/callback")
    R<Void> payCallback(@RequestParam("orderSn") String orderSn,
                        @RequestParam("paySn") String paySn,
                        @RequestParam("payType") Integer payType);

    @GetMapping("/pay-info/{orderSn}")
    R<Map<String, Object>> getPayInfo(@PathVariable("orderSn") String orderSn);
}
