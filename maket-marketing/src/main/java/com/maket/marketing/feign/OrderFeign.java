package com.maket.marketing.feign;

import com.maket.common.result.R;
import com.maket.marketing.feign.fallback.OrderFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.Map;

@FeignClient(name = "maket-order", contextId = "marketingOrderFeign", fallbackFactory = OrderFeignFallback.class)
public interface OrderFeign {

    @PostMapping("/order/presale/deposit")
    R<Map<String, Object>> createPresaleDeposit(@RequestParam("activityId") Long activityId,
                                                @RequestParam("productId") Long productId,
                                                @RequestParam("deposit") BigDecimal deposit,
                                                @RequestParam(value = "productName", required = false) String productName);

    @PostMapping("/order/presale/final")
    R<Void> openFinalPayment(@RequestParam("orderId") Long orderId,
                             @RequestParam("activityId") Long activityId,
                             @RequestParam("finalAmount") BigDecimal finalAmount);
}
