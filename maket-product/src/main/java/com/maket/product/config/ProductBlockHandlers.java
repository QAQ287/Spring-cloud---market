package com.maket.product.config;

import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowException;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;

/**
 * 商品服务 Sentinel BlockHandler（P1-4 服务降级）
 * <p>
 * 所有方法必须为 static，且与原方法同参 + 末尾追加 BlockException。
 * 限流/熔断/热点参数触发时返回友好提示，避免暴露 5xx。
 */
@Slf4j
public class ProductBlockHandlers {

    /**
     * 商品详情热点参数限流 / QPS 限流降级
     */
    public static R<?> productDetailBlockHandler(Long id, BlockException ex) {
        if (ex instanceof ParamFlowException) {
            log.warn("[Sentinel] 商品详情热点参数限流 productId={}", id);
            return R.fail(429, "该商品访问过热，请稍后再试");
        }
        if (ex instanceof DegradeException) {
            log.warn("[Sentinel] 商品详情熔断降级 productId={}", id);
            return R.fail(503, "商品详情服务暂时不可用，已熔断降级");
        }
        log.warn("[Sentinel] 商品详情限流 productId={} type={}", id, ex.getClass().getSimpleName());
        return R.fail(429, "商品详情访问繁忙，请稍后再试");
    }

    /**
     * SKU 查询限流降级
     */
    public static R<?> skuListBlockHandler(Long spuId, BlockException ex) {
        log.warn("[Sentinel] SKU 查询限流 spuId={} type={}", spuId, ex.getClass().getSimpleName());
        return R.fail(429, "商品规格查询繁忙，请稍后再试");
    }
}
