package com.maket.user.feign;

import com.maket.common.result.R;
import com.maket.user.feign.fallback.ProductFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/**
 * 商品服务Feign客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-product", fallbackFactory = ProductFeignFallback.class)
public interface ProductFeign {

    @GetMapping("/product/detail/{id}")
    R<Map<String, Object>> getProductDetail(@PathVariable("id") Long id);
}
