package com.maket.admin.feign.fallback;

import com.maket.admin.feign.StaffFeign;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 员工管理 Feign 熔断降级工厂（调用 maket-auth 的员工账号管理）
 * <p>
 * 触发场景：maket-auth 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：写入操作直接返回失败，查询返回空分页，避免业务逻辑混乱
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class StaffFeignFallback implements FallbackFactory<StaffFeign> {

    @Override
    public StaffFeign create(Throwable cause) {
        log.error("[FeignFallback] StaffFeign 调用失败，触发降级: {}", cause.getMessage());
        return new StaffFeign() {
            @Override
            public R<Map<String, Object>> createStaff(Map<String, Object> params) {
                log.warn("[FeignFallback] createStaff 降级 params={}", params);
                return R.fail(503, "认证服务不可用，员工创建失败");
            }

            @Override
            public R<PageResult<Map<String, Object>>> getStaffList(int page, int size, String keyword) {
                log.warn("[FeignFallback] getStaffList 降级 page={} size={} keyword={}", page, size, keyword);
                return R.fail(503, "认证服务不可用，员工列表查询失败");
            }

            @Override
            public R<Void> activateStaff(Map<String, Object> params) {
                log.warn("[FeignFallback] activateStaff 降级 params={}", params);
                return R.fail(503, "认证服务不可用，员工激活失败");
            }

            @Override
            public R<Void> updateStaffStatus(Long userId, Integer status) {
                log.warn("[FeignFallback] updateStaffStatus 降级 userId={} status={}", userId, status);
                return R.fail(503, "认证服务不可用，员工状态更新失败");
            }

            @Override
            public R<Map<String, Object>> resetActivation(Long userId) {
                log.warn("[FeignFallback] resetActivation 降级 userId={}", userId);
                return R.fail(503, "认证服务不可用，激活重置失败");
            }
        };
    }
}
