package com.maket.order.feign.fallback;

import com.maket.common.result.R;
import com.maket.order.feign.PointsFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 用户积分服务 Feign 熔断降级工厂（P1-2）
 * <p>
 * 降级策略：积分奖励为非关键链路，失败时静默忽略
 * （订单已创建成功，积分发放失败不应影响主流程）
 */
@Slf4j
@Component
public class PointsFeignFallback implements FallbackFactory<PointsFeign> {

    @Override
    public PointsFeign create(Throwable cause) {
        log.error("[FeignFallback] PointsFeign 调用失败，触发降级: {}", cause.getMessage());
        return new PointsFeign() {
            @Override
            public R<Void> rewardPoints(Long userId, Long orderId, BigDecimal orderAmount) {
                log.warn("[FeignFallback] rewardPoints 降级 userId={} orderId={}（积分发放延迟）", userId, orderId);
                return R.fail(503, "用户服务不可用，积分奖励延迟发放");
            }
        };
    }
}
