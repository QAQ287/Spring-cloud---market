package com.maket.auth.feign.fallback;

import com.maket.auth.feign.StoreFeign;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 店铺服务 Feign 熔断降级工厂
 * <p>
 * 触发场景：maket-store 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：登录链路依赖，返回 null storeId，由上层判断是否为商家登录
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class StoreFeignFallback implements FallbackFactory<StoreFeign> {

    @Override
    public StoreFeign create(Throwable cause) {
        log.error("[FeignFallback] StoreFeign 调用失败，触发降级: {}", cause.getMessage());
        return new StoreFeign() {
            @Override
            public R<Long> getStoreIdByUserId(Long userId) {
                log.warn("[FeignFallback] getStoreIdByUserId 降级 userId={}", userId);
                return R.fail(503, "店铺服务不可用，店铺信息查询失败");
            }
        };
    }
}
