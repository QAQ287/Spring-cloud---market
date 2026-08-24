package com.maket.store.feign.fallback;

import com.maket.common.result.R;
import com.maket.store.feign.ProductFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 商品服务 Feign 熔断降级工厂（商家端统计链路）
 * <p>
 * 触发场景：maket-product 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：统计查询返回空数据，避免页面空白
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class ProductFeignFallback implements FallbackFactory<ProductFeign> {

    @Override
    public ProductFeign create(Throwable cause) {
        log.error("[FeignFallback] ProductFeign 调用失败，触发降级: {}", cause.getMessage());
        return new ProductFeign() {
            @Override
            public R<Long> getTotalProducts() {
                log.warn("[FeignFallback] getTotalProducts 降级");
                return R.fail(503, "商品服务不可用，商品总数查询失败");
            }

            @Override
            public R<Map<String, Object>> getStockStats() {
                log.warn("[FeignFallback] getStockStats 降级");
                return R.fail(503, "商品服务不可用，库存统计查询失败");
            }
        };
    }
}
