package com.maket.common.cache;

import com.maket.common.constant.RedisKeyConst;
import com.maket.common.utils.RedisUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * 缓存预热服务
 */
@Service
public class CacheWarmUpService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CacheWarmUpService.class);

    private final RedisUtil redisUtil;

    public CacheWarmUpService(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    @Override
    public void run(String... args) {
        log.info("开始缓存预热...");
        long startTime = System.currentTimeMillis();

        // 异步预热各模块缓存
        CompletableFuture.allOf(
                CompletableFuture.runAsync(this::warmUpProductCache),
                CompletableFuture.runAsync(this::warmUpCategoryCache),
                CompletableFuture.runAsync(this::warmUpConfigCache),
                CompletableFuture.runAsync(this::warmUpCouponCache)
        ).join();

        long duration = System.currentTimeMillis() - startTime;
        log.info("缓存预热完成，耗时: {}ms", duration);
    }

    /**
     * 预热商品缓存
     */
    public void warmUpProductCache() {
        try {
            // 清除旧缓存，首次访问时由业务层从数据库加载
            redisUtil.delete(RedisKeyConst.PRODUCT_RECOMMEND);
            log.info("商品缓存预热完成");
        } catch (Exception e) {
            log.error("商品缓存预热失败", e);
        }
    }

    /**
     * 预热分类缓存
     */
    public void warmUpCategoryCache() {
        try {
            // 清除旧缓存，首次访问时由业务层从数据库加载
            redisUtil.delete(RedisKeyConst.CATEGORY_TREE);
            log.info("分类缓存预热完成");
        } catch (Exception e) {
            log.error("分类缓存预热失败", e);
        }
    }

    /**
     * 预热配置缓存
     */
    public void warmUpConfigCache() {
        try {
            // 清除旧缓存，首次访问时由业务层从数据库加载
            redisUtil.delete(RedisKeyConst.SYSTEM_CONFIG);
            log.info("配置缓存预热完成");
        } catch (Exception e) {
            log.error("配置缓存预热失败", e);
        }
    }

    /**
     * 预热优惠券缓存
     */
    public void warmUpCouponCache() {
        try {
            // 清除旧缓存，首次访问时由业务层从数据库加载
            redisUtil.delete(RedisKeyConst.COUPON_LIST);
            log.info("优惠券缓存预热完成");
        } catch (Exception e) {
            log.error("优惠券缓存预热失败", e);
        }
    }

    /**
     * 手动触发缓存预热
     */
    public void triggerWarmUp() {
        log.info("手动触发缓存预热...");
        warmUpProductCache();
        warmUpCategoryCache();
        warmUpConfigCache();
        warmUpCouponCache();
        log.info("手动缓存预热完成");
    }

    /**
     * 刷新指定缓存
     */
    public void refreshCache(String cacheKey) {
        switch (cacheKey.toLowerCase()) {
            case "product" -> warmUpProductCache();
            case "category" -> warmUpCategoryCache();
            case "config" -> warmUpConfigCache();
            case "coupon" -> warmUpCouponCache();
            default -> log.warn("未知缓存类型: {}", cacheKey);
        }
    }

    /**
     * 获取缓存统计信息
     */
    public java.util.Map<String, Object> getCacheStats() {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("productCacheExists", redisUtil.hasKey(RedisKeyConst.PRODUCT_RECOMMEND));
        stats.put("categoryCacheExists", redisUtil.hasKey(RedisKeyConst.CATEGORY_TREE));
        stats.put("configCacheExists", redisUtil.hasKey(RedisKeyConst.SYSTEM_CONFIG));
        stats.put("couponCacheExists", redisUtil.hasKey(RedisKeyConst.COUPON_LIST));
        return stats;
    }
}