package com.maket.order.config;

import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import com.maket.common.result.R;
import com.maket.order.dto.CreateOrderDTO;
import lombok.extern.slf4j.Slf4j;

/**
 * 订单服务 Sentinel BlockHandler（P1-4 服务降级）
 * <p>
 * 限流/熔断触发时返回友好提示，避免暴露 5xx。
 * 方法必须为 static，且与原方法同参 + 末尾追加 BlockException。
 */
@Slf4j
public class OrderBlockHandlers {

    /**
     * 创建订单限流降级
     * 触发场景：下单 QPS 超过阈值（200 QPS）或熔断器打开
     */
    public static R<?> createOrderBlockHandler(CreateOrderDTO dto, BlockException ex) {
        if (ex instanceof DegradeException) {
            log.error("[Sentinel] 创建订单熔断降级 orderType={} token={}", dto.getOrderType(), dto.getIdempotentToken());
            return R.fail(503, "下单服务暂时不可用，系统已熔断保护，请稍后重试");
        }
        log.warn("[Sentinel] 创建订单限流 orderType={} type={}",
                dto.getOrderType(), ex.getClass().getSimpleName());
        return R.fail(429, "当前下单人数过多，请稍后再试");
    }

    /**
     * 取消订单限流降级
     */
    public static R<?> cancelOrderBlockHandler(String orderSn, String reason, BlockException ex) {
        log.warn("[Sentinel] 取消订单限流 orderSn={} type={}", orderSn, ex.getClass().getSimpleName());
        return R.fail(429, "取消订单请求繁忙，请稍后再试");
    }

    /**
     * 支付回调限流降级
     */
    public static R<?> payCallbackBlockHandler(String orderSn, String paySn, Integer payType, BlockException ex) {
        log.warn("[Sentinel] 支付回调限流 orderSn={} type={}", orderSn, ex.getClass().getSimpleName());
        return R.fail(429, "支付回调处理繁忙，请稍后重试");
    }
}
