package com.maket.admin.controller;

import com.maket.common.cache.CacheWarmUpService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 缓存管理控制器
 */
@Tag(name = "缓存管理")
@RestController
@RequestMapping("/cache")
@RequiredArgsConstructor
public class CacheController {

    private final CacheWarmUpService cacheWarmUpService;

    @Operation(summary = "触发缓存预热")
    @PostMapping("/warmup")
    public R<Void> warmUpCache() {
        cacheWarmUpService.triggerWarmUp();
        return R.ok();
    }

    @Operation(summary = "刷新指定缓存")
    @PostMapping("/refresh/{cacheKey}")
    public R<Void> refreshCache(@PathVariable("cacheKey") String cacheKey) {
        cacheWarmUpService.refreshCache(cacheKey);
        return R.ok();
    }

    @Operation(summary = "获取缓存统计信息")
    @GetMapping("/stats")
    public R<Map<String, Object>> getCacheStats() {
        return R.ok(cacheWarmUpService.getCacheStats());
    }
}