package com.maket.admin.feign.fallback;

import com.maket.admin.feign.StoreManageFeign;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 商家服务 Feign 熔断降级工厂（违规管理）
 * <p>
 * 触发场景：maket-store 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：写入操作直接返回失败，查询返回失败提示，避免业务逻辑混乱
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class StoreManageFeignFallback implements FallbackFactory<StoreManageFeign> {

    @Override
    public StoreManageFeign create(Throwable cause) {
        log.error("[FeignFallback] StoreManageFeign 调用失败，触发降级: {}", cause.getMessage());
        return new StoreManageFeign() {
            @Override
            public R<PageResult<Map<String, Object>>> getStoreViolationList(int page, int size, String keyword) {
                log.warn("[FeignFallback] getStoreViolationList 降级 page={} size={} keyword={}", page, size, keyword);
                return R.fail(503, "商家服务不可用，违规列表查询失败");
            }

            @Override
            public R<Void> addStoreViolation(Map<String, Object> violation) {
                log.warn("[FeignFallback] addStoreViolation 降级");
                return R.fail(503, "商家服务不可用，违规记录添加失败");
            }

            @Override
            public R<Void> handleStoreViolation(Long id, String penalty, String handler) {
                log.warn("[FeignFallback] handleStoreViolation 降级 id={} penalty={}", id, penalty);
                return R.fail(503, "商家服务不可用，违规处理失败");
            }

            @Override
            public R<Void> revokeStoreViolation(Long id, String handler) {
                log.warn("[FeignFallback] revokeStoreViolation 降级 id={}", id);
                return R.fail(503, "商家服务不可用，违规撤销失败");
            }
        };
    }
}
