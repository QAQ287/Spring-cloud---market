package com.maket.order.feign.fallback;

import com.maket.common.result.R;
import com.maket.order.feign.ProductFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 商品服务 Feign 熔断降级工厂（P1-2）
 * <p>
 * 触发场景：maket-product 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：返回失败状态，OrderService 据此回滚或抛业务异常
 */
@Slf4j
@Component
public class ProductFeignFallback implements FallbackFactory<ProductFeign> {

    @Override
    public ProductFeign create(Throwable cause) {
        log.error("[FeignFallback] ProductFeign 调用失败，触发降级: {}", cause.getMessage());
        return new ProductFeign() {
            @Override
            public R<Void> lockStock(Long skuId, int count) {
                log.warn("[FeignFallback] lockStock 降级 skuId={} count={}", skuId, count);
                return R.fail(503, "商品服务不可用，库存锁定失败");
            }

            @Override
            public R<Void> unlockStock(Long skuId, int count) {
                log.warn("[FeignFallback] unlockStock 降级 skuId={} count={}", skuId, count);
                return R.fail(503, "商品服务不可用，库存解锁失败");
            }

            @Override
            public R<Void> confirmStock(Long skuId, int count) {
                log.warn("[FeignFallback] confirmStock 降级 skuId={} count={}", skuId, count);
                return R.fail(503, "商品服务不可用，库存确认失败");
            }

            @Override
            public R<Void> restoreStock(Long skuId, int count) {
                log.warn("[FeignFallback] restoreStock 降级 skuId={} count={}", skuId, count);
                return R.fail(503, "商品服务不可用，库存回补失败");
            }

            @Override
            public R<Map<String, Object>> getSkuQuote(Long skuId) {
                log.warn("[FeignFallback] getSkuQuote 降级 skuId={}", skuId);
                return R.fail(503, "商品服务不可用，无法获取成交价");
            }
        };
    }
}
