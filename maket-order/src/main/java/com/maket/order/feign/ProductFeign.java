package com.maket.order.feign;

import com.maket.common.result.R;
import com.maket.order.feign.fallback.ProductFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * 商品服务 Feign 客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-product", fallbackFactory = ProductFeignFallback.class)
public interface ProductFeign {

    @PostMapping("/product/stock/lock/{skuId}")
    R<Void> lockStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count);

    @PostMapping("/product/stock/unlock/{skuId}")
    R<Void> unlockStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count);

    @PostMapping("/product/stock/confirm/{skuId}")
    R<Void> confirmStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count);

    @PostMapping("/product/stock/restore/{skuId}")
    R<Void> restoreStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count);

    @GetMapping("/product/sku/item/{skuId}")
    R<Map<String, Object>> getSkuQuote(@PathVariable("skuId") Long skuId);
}
