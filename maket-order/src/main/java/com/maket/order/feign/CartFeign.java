package com.maket.order.feign;

import com.maket.common.result.R;
import com.maket.order.feign.fallback.CartFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "maket-cart", fallbackFactory = CartFeignFallback.class)
public interface CartFeign {

    @PostMapping("/cart/internal/remove")
    R<Void> removeAfterOrder(@RequestParam("userId") Long userId, @RequestBody List<Long> skuIds);
}
