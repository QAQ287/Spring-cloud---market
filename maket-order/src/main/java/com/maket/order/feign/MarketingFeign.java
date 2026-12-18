package com.maket.order.feign;

import com.maket.common.result.R;
import com.maket.order.feign.fallback.MarketingFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

/**
 * 营销服务 Feign 客户端
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-marketing", fallbackFactory = MarketingFeignFallback.class)
public interface MarketingFeign {

    @PostMapping("/marketing/coupon/use/internal/{couponId}")
    R<BigDecimal> useCoupon(@PathVariable("couponId") Long couponId,
                            @RequestParam("orderAmount") BigDecimal orderAmount,
                            @RequestParam("userId") Long userId);

    @PostMapping("/marketing/redpacket/use/internal/{redPacketId}")
    R<BigDecimal> useRedPacket(@PathVariable("redPacketId") Long redPacketId,
                                @RequestParam("orderAmount") BigDecimal orderAmount,
                                @RequestParam("userId") Long userId);

    @GetMapping("/marketing/coupon/preview/internal/{couponId}")
    R<BigDecimal> previewCoupon(@PathVariable("couponId") Long couponId,
                                @RequestParam("orderAmount") BigDecimal orderAmount,
                                @RequestParam("userId") Long userId);

    @GetMapping("/marketing/redpacket/preview/internal/{redPacketId}")
    R<BigDecimal> previewRedPacket(@PathVariable("redPacketId") Long redPacketId,
                                   @RequestParam("orderAmount") BigDecimal orderAmount,
                                   @RequestParam("userId") Long userId);

    @GetMapping("/marketing/full-reduction/calculate")
    R<BigDecimal> calculateFullReduction(@RequestParam("orderAmount") BigDecimal orderAmount,
                                         @RequestParam(value = "storeId", required = false) Long storeId);

    @PostMapping("/marketing/seckill/stock/restore/{activityId}")
    R<Void> restoreSeckillStock(@PathVariable("activityId") Long activityId);

    @PostMapping("/marketing/presale/stock/restore/{activityId}")
    R<Void> restorePresaleStock(@PathVariable("activityId") Long activityId);
}
