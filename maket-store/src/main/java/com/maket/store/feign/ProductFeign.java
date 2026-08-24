package com.maket.store.feign;

import com.maket.common.result.R;
import com.maket.store.feign.fallback.ProductFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

/**
 * 商品服务 Feign 客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-product", fallbackFactory = ProductFeignFallback.class)
public interface ProductFeign {

    @GetMapping("/product/stats/total")
    R<Long> getTotalProducts();

    @GetMapping("/product/stats/stock")
    R<Map<String, Object>> getStockStats();
}
