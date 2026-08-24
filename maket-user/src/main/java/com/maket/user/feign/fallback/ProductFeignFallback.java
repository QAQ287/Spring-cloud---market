package com.maket.user.feign.fallback;

import com.maket.common.result.R;
import com.maket.user.feign.ProductFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 商品服务 Feign 熔断降级工厂（C 端商品详情查询）
 * <p>
 * 触发场景：maket-product 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：返回失败提示，由上层展示降级页或缓存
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
            public R<Map<String, Object>> getProductDetail(Long id) {
                log.warn("[FeignFallback] getProductDetail 降级 id={}", id);
                return R.fail(503, "商品服务不可用，商品详情获取失败");
            }
        };
    }
}
