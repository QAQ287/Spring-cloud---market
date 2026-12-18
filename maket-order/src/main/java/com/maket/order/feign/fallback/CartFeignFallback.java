package com.maket.order.feign.fallback;

import com.maket.common.result.R;
import com.maket.order.feign.CartFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class CartFeignFallback implements FallbackFactory<CartFeign> {

    @Override
    public CartFeign create(Throwable cause) {
        log.error("[FeignFallback] CartFeign 调用失败: {}", cause.getMessage());
        return (userId, skuIds) -> R.fail(503, "购物车服务不可用");
    }
}
