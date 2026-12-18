package com.maket.admin.feign.fallback;

import com.maket.admin.feign.MarketingFeign;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 营销服务 Feign 熔断降级工厂（活动聚合查询 + 创建/状态管理）
 * <p>
 * 触发场景：maket-marketing 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：查询返回失败提示，写入/状态更新直接返回失败，避免业务逻辑混乱
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class MarketingFeignFallback implements FallbackFactory<MarketingFeign> {

    private static final String SERVICE_DOWN = "营销服务不可用";

    @Override
    public MarketingFeign create(Throwable cause) {
        log.error("[FeignFallback] MarketingFeign 调用失败，触发降级: {}", cause.getMessage());
        return new MarketingFeign() {
            // ==================== 列表查询 ====================
            @Override
            public R<PageResult<Map<String, Object>>> getCouponList(int page, int size) {
                log.warn("[FeignFallback] getCouponList 降级 page={} size={}", page, size);
                return R.fail(503, SERVICE_DOWN + "，优惠券列表查询失败");
            }

            @Override
            public R<PageResult<Map<String, Object>>> getSeckillList(int page, int size) {
                log.warn("[FeignFallback] getSeckillList 降级 page={} size={}", page, size);
                return R.fail(503, SERVICE_DOWN + "，秒杀活动列表查询失败");
            }

            @Override
            public R<PageResult<Map<String, Object>>> getGroupBuyList(int page, int size) {
                log.warn("[FeignFallback] getGroupBuyList 降级 page={} size={}", page, size);
                return R.fail(503, SERVICE_DOWN + "，拼团活动列表查询失败");
            }

            @Override
            public R<PageResult<Map<String, Object>>> getPresaleList(int page, int size) {
                log.warn("[FeignFallback] getPresaleList 降级 page={} size={}", page, size);
                return R.fail(503, SERVICE_DOWN + "，预售活动列表查询失败");
            }

            @Override
            public R<PageResult<Map<String, Object>>> getFullReductionList(int page, int size) {
                log.warn("[FeignFallback] getFullReductionList 降级 page={} size={}", page, size);
                return R.fail(503, SERVICE_DOWN + "，满减活动列表查询失败");
            }

            @Override
            public R<PageResult<Map<String, Object>>> getComboList(int page, int size) {
                log.warn("[FeignFallback] getComboList 降级 page={} size={}", page, size);
                return R.fail(503, SERVICE_DOWN + "，组合套餐列表查询失败");
            }

            @Override
            public R<PageResult<Map<String, Object>>> getDistributionList(int page, int size) {
                log.warn("[FeignFallback] getDistributionList 降级 page={} size={}", page, size);
                return R.fail(503, SERVICE_DOWN + "，分销活动列表查询失败");
            }

            // ==================== 活动创建 ====================
            @Override
            public R<?> createCoupon(Map<String, Object> params) {
                log.warn("[FeignFallback] createCoupon 降级");
                return R.fail(503, SERVICE_DOWN + "，优惠券创建失败");
            }

            @Override
            public R<?> createSeckill(Map<String, Object> params) {
                log.warn("[FeignFallback] createSeckill 降级");
                return R.fail(503, SERVICE_DOWN + "，秒杀活动创建失败");
            }

            @Override
            public R<?> createGroupBuy(Map<String, Object> params) {
                log.warn("[FeignFallback] createGroupBuy 降级");
                return R.fail(503, SERVICE_DOWN + "，拼团活动创建失败");
            }

            @Override
            public R<?> createPresale(Map<String, Object> params) {
                log.warn("[FeignFallback] createPresale 降级");
                return R.fail(503, SERVICE_DOWN + "，预售活动创建失败");
            }

            @Override
            public R<?> createFullReduction(Map<String, Object> params) {
                log.warn("[FeignFallback] createFullReduction 降级");
                return R.fail(503, SERVICE_DOWN + "，满减活动创建失败");
            }

            @Override
            public R<?> createCombo(Map<String, Object> params) {
                log.warn("[FeignFallback] createCombo 降级");
                return R.fail(503, SERVICE_DOWN + "，组合套餐创建失败");
            }

            @Override
            public R<?> createDistribution(Map<String, Object> params) {
                log.warn("[FeignFallback] createDistribution 降级");
                return R.fail(503, SERVICE_DOWN + "，分销活动创建失败");
            }

            // ==================== 状态更新 ====================
            @Override
            public R<Void> updateCouponStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updateCouponStatus 降级 id={} status={}", id, status);
                return R.fail(503, SERVICE_DOWN + "，优惠券状态更新失败");
            }

            @Override
            public R<Void> updateSeckillStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updateSeckillStatus 降级 id={} status={}", id, status);
                return R.fail(503, SERVICE_DOWN + "，秒杀活动状态更新失败");
            }

            @Override
            public R<Void> updateGroupBuyStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updateGroupBuyStatus 降级 id={} status={}", id, status);
                return R.fail(503, SERVICE_DOWN + "，拼团活动状态更新失败");
            }

            @Override
            public R<Void> updatePresaleStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updatePresaleStatus 降级 id={} status={}", id, status);
                return R.fail(503, SERVICE_DOWN + "，预售活动状态更新失败");
            }

            @Override
            public R<Void> updateFullReductionStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updateFullReductionStatus 降级 id={} status={}", id, status);
                return R.fail(503, SERVICE_DOWN + "，满减活动状态更新失败");
            }

            @Override
            public R<Void> updateComboStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updateComboStatus 降级 id={} status={}", id, status);
                return R.fail(503, SERVICE_DOWN + "，组合套餐状态更新失败");
            }

            @Override
            public R<Void> updateDistributionStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updateDistributionStatus 降级 id={} status={}", id, status);
                return R.fail(503, SERVICE_DOWN + "，分销活动状态更新失败");
            }
        };
    }
}
