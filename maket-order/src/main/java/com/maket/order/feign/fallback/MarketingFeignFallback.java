package com.maket.order.feign.fallback;

import com.maket.common.result.R;
import com.maket.order.feign.MarketingFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 营销服务 Feign 熔断降级工厂（P1-2）
 * <p>
 * 降级策略：返回折扣金额为 0，订单流程继续不阻断
 * （优惠券/红包使用失败不应影响主流程下单）
 */
@Slf4j
@Component
public class MarketingFeignFallback implements FallbackFactory<MarketingFeign> {

    @Override
    public MarketingFeign create(Throwable cause) {
        log.error("[FeignFallback] MarketingFeign 调用失败，触发降级: {}", cause.getMessage());
        return new MarketingFeign() {
            @Override
            public R<BigDecimal> useCoupon(Long couponId, BigDecimal orderAmount, Long userId) {
                log.warn("[FeignFallback] useCoupon 降级 couponId={} userId={}", couponId, userId);
                return R.fail(503, "营销服务不可用，优惠券抵扣降级为 0");
            }

            @Override
            public R<BigDecimal> useRedPacket(Long redPacketId, BigDecimal orderAmount, Long userId) {
                log.warn("[FeignFallback] useRedPacket 降级 redPacketId={} userId={}", redPacketId, userId);
                return R.fail(503, "营销服务不可用，红包抵扣降级为 0");
            }

            @Override
            public R<BigDecimal> previewCoupon(Long couponId, BigDecimal orderAmount, Long userId) {
                return R.fail(503, "营销服务不可用，优惠券不可用");
            }

            @Override
            public R<BigDecimal> previewRedPacket(Long redPacketId, BigDecimal orderAmount, Long userId) {
                return R.fail(503, "营销服务不可用，红包不可用");
            }

            @Override
            public R<BigDecimal> calculateFullReduction(BigDecimal orderAmount, Long storeId) {
                return R.fail(503, "营销服务不可用");
            }

            @Override
            public R<Void> restoreSeckillStock(Long activityId) {
                return R.fail(503, "营销服务不可用，秒杀库存回补失败");
            }

            @Override
            public R<Void> restorePresaleStock(Long activityId) {
                return R.fail(503, "营销服务不可用，预售库存回补失败");
            }
        };
    }
}
