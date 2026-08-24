package com.maket.admin.feign;

import com.maket.admin.feign.fallback.StoreManageFeignFallback;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 商家服务Feign客户端（违规管理）
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-store", fallbackFactory = StoreManageFeignFallback.class)
public interface StoreManageFeign {

    @GetMapping("/store/manage/violation/list")
    R<PageResult<Map<String, Object>>> getStoreViolationList(
            @RequestParam("page") int page,
            @RequestParam("size") int size,
            @RequestParam(value = "keyword", required = false) String keyword);

    @PostMapping("/store/manage/violation")
    R<Void> addStoreViolation(@RequestBody Map<String, Object> violation);

    @PostMapping("/store/manage/violation/handle/{id}")
    R<Void> handleStoreViolation(
            @PathVariable("id") Long id,
            @RequestParam("penalty") String penalty,
            @RequestParam("handler") String handler);

    @PostMapping("/store/manage/violation/revoke/{id}")
    R<Void> revokeStoreViolation(
            @PathVariable("id") Long id,
            @RequestParam("handler") String handler);
}
