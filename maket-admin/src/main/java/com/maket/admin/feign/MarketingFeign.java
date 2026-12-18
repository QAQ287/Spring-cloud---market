package com.maket.admin.feign;

import com.maket.admin.feign.fallback.MarketingFeignFallback;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 营销服务Feign客户端（活动聚合查询 + 创建/状态管理）
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-marketing", fallbackFactory = MarketingFeignFallback.class)
public interface MarketingFeign {

    // ==================== 列表查询 ====================
    @GetMapping("/marketing/coupon/list")
    R<PageResult<Map<String, Object>>> getCouponList(@RequestParam("page") int page, @RequestParam("size") int size);

    @GetMapping("/marketing/seckill/list")
    R<PageResult<Map<String, Object>>> getSeckillList(@RequestParam("page") int page, @RequestParam("size") int size);

    @GetMapping("/marketing/group-buy/list")
    R<PageResult<Map<String, Object>>> getGroupBuyList(@RequestParam("page") int page, @RequestParam("size") int size);

    @GetMapping("/marketing/presale/list")
    R<PageResult<Map<String, Object>>> getPresaleList(@RequestParam("page") int page, @RequestParam("size") int size);

    @GetMapping("/marketing/full-reduction/list")
    R<PageResult<Map<String, Object>>> getFullReductionList(@RequestParam("page") int page, @RequestParam("size") int size);

    @GetMapping("/marketing/combo/list")
    R<PageResult<Map<String, Object>>> getComboList(@RequestParam("page") int page, @RequestParam("size") int size);

    @GetMapping("/marketing/distribution/list")
    R<PageResult<Map<String, Object>>> getDistributionList(@RequestParam("page") int page, @RequestParam("size") int size);

    // ==================== 活动创建 ====================
    @PostMapping("/marketing/coupon/create")
    R<?> createCoupon(@RequestBody Map<String, Object> params);

    @PostMapping("/marketing/seckill/create")
    R<?> createSeckill(@RequestBody Map<String, Object> params);

    @PostMapping("/marketing/group-buy/create")
    R<?> createGroupBuy(@RequestBody Map<String, Object> params);

    @PostMapping("/marketing/presale/create")
    R<?> createPresale(@RequestBody Map<String, Object> params);

    @PostMapping("/marketing/full-reduction/create")
    R<?> createFullReduction(@RequestBody Map<String, Object> params);

    @PostMapping("/marketing/combo")
    R<?> createCombo(@RequestBody Map<String, Object> params);

    @PostMapping("/marketing/distribution/create")
    R<?> createDistribution(@RequestBody Map<String, Object> params);

    // ==================== 状态更新 ====================
    @PutMapping("/marketing/coupon/list/status/{id}")
    R<Void> updateCouponStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

    @PutMapping("/marketing/seckill/list/status/{id}")
    R<Void> updateSeckillStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

    @PutMapping("/marketing/group-buy/list/status/{id}")
    R<Void> updateGroupBuyStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

    @PutMapping("/marketing/presale/list/status/{id}")
    R<Void> updatePresaleStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

    @PutMapping("/marketing/full-reduction/list/status/{id}")
    R<Void> updateFullReductionStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

    @PutMapping("/marketing/combo/list/status/{id}")
    R<Void> updateComboStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

    @PutMapping("/marketing/distribution/list/status/{id}")
    R<Void> updateDistributionStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);
}
