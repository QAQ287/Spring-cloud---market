package com.maket.store.feign.fallback;

import com.maket.common.result.R;
import com.maket.store.feign.AuthFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证服务 Feign 熔断降级工厂（商家端子账号管理链路）
 * <p>
 * 触发场景：maket-auth 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：写入操作返回失败，查询返回空数据
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class AuthFeignFallback implements FallbackFactory<AuthFeign> {

    @Override
    public AuthFeign create(Throwable cause) {
        log.error("[FeignFallback] AuthFeign 调用失败，触发降级: {}", cause.getMessage());
        return new AuthFeign() {
            @Override
            public R<Void> addMerchantRole(Long userId) {
                log.warn("[FeignFallback] addMerchantRole 降级 userId={}", userId);
                return R.fail(503, "认证服务不可用，商家角色追加失败");
            }

            @Override
            public R<Long> createMerchantStaff(Map<String, Object> params) {
                log.warn("[FeignFallback] createMerchantStaff 降级 params={}", params);
                return R.fail(503, "认证服务不可用，子账号创建失败");
            }

            @Override
            public R<Void> updateMerchantStaff(Long userId, Map<String, Object> params) {
                log.warn("[FeignFallback] updateMerchantStaff 降级 userId={}", userId);
                return R.fail(503, "认证服务不可用，子账号更新失败");
            }

            @Override
            public R<Map<Long, Map<String, Object>>> batchGetUserInfo(List<Long> userIds) {
                log.warn("[FeignFallback] batchGetUserInfo 降级 userIds={}", userIds);
                return R.fail(503, "认证服务不可用，用户信息批量查询失败");
            }

            @Override
            public R<Void> updateUserStatus(Long userId, Integer status) {
                log.warn("[FeignFallback] updateUserStatus 降级 userId={} status={}", userId, status);
                return R.fail(503, "认证服务不可用，用户状态更新失败");
            }
        };
    }
}
