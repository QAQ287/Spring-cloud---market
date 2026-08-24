package com.maket.auth.feign.fallback;

import com.maket.auth.feign.AdminRbacFeign;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营端 RBAC Feign 熔断降级工厂
 * <p>
 * 触发场景：maket-admin 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：登录链路关键依赖，返回空角色+空权限，由上层决定是否放行
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class AdminRbacFeignFallback implements FallbackFactory<AdminRbacFeign> {

    @Override
    public AdminRbacFeign create(Throwable cause) {
        log.error("[FeignFallback] AdminRbacFeign 调用失败，触发降级: {}", cause.getMessage());
        return new AdminRbacFeign() {
            @Override
            public R<List<String>> getRoleKeysByUserId(Long userId) {
                log.warn("[FeignFallback] getRoleKeysByUserId 降级 userId={}", userId);
                return R.fail(503, "运营服务不可用，角色查询失败");
            }

            @Override
            public R<List<String>> getPermissionCodesByUserId(Long userId) {
                log.warn("[FeignFallback] getPermissionCodesByUserId 降级 userId={}", userId);
                return R.fail(503, "运营服务不可用，权限查询失败");
            }

            @Override
            public R<Map<String, Object>> getUserAuth(Long userId) {
                log.warn("[FeignFallback] getUserAuth 降级 userId={}", userId);
                Map<String, Object> empty = new HashMap<>();
                empty.put("roles", new ArrayList<>());
                empty.put("permissions", new ArrayList<>());
                return R.fail(503, "运营服务不可用，鉴权数据获取失败");
            }
        };
    }
}
