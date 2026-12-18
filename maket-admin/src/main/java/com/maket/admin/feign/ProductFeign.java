package com.maket.admin.feign;

import com.maket.admin.feign.fallback.ProductFeignFallback;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

/**
 * 商品服务Feign客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-product", fallbackFactory = ProductFeignFallback.class)
public interface ProductFeign {

    @GetMapping("/product/stats/total")
    R<Long> getTotalProducts();

    @GetMapping("/product/stats/sales-total")
    R<Long> getTotalSales();

    /** 商品分类占比（供运营大盘） */
    @GetMapping("/product/stats/category-dist")
    R<List<Map<String, Object>>> getCategoryDistribution();
}