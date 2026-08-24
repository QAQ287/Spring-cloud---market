package com.maket.auth.feign;

import com.maket.auth.feign.fallback.StoreFeignFallback;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 店铺服务 Feign 客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-store", fallbackFactory = StoreFeignFallback.class)
public interface StoreFeign {

    /**
     * 按 userId 查询店铺ID（登录流程内部调用，显式传 userId，不依赖请求上下文）
     *
     * 说明：各业务服务 Sa-Token 使用不同 Redis database，session 跨服务不共享，
     * 登录时 auth 服务显式传 userId，避免 store 服务依赖 UserContext 拿不到登录态。
     */
    @GetMapping("/store/get-store-id")
    R<Long> getStoreIdByUserId(@RequestParam("userId") Long userId);
}
