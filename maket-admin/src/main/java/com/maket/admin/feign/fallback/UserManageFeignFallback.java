package com.maket.admin.feign.fallback;

import com.maket.admin.feign.UserManageFeign;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 用户管理服务 Feign 熔断降级工厂（运营后台用户管理）
 * <p>
 * 触发场景：maket-user 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：写入操作直接返回失败，查询返回失败提示，避免业务逻辑混乱
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class UserManageFeignFallback implements FallbackFactory<UserManageFeign> {

    @Override
    public UserManageFeign create(Throwable cause) {
        log.error("[FeignFallback] UserManageFeign 调用失败，触发降级: {}", cause.getMessage());
        return new UserManageFeign() {
            @Override
            public R<PageResult<Map<String, Object>>> getUserList(int page, int size, String keyword) {
                log.warn("[FeignFallback] getUserList 降级 page={} size={} keyword={}", page, size, keyword);
                return R.fail(503, "用户服务不可用，用户列表查询失败");
            }

            @Override
            public R<Void> createUser(Map<String, Object> user) {
                log.warn("[FeignFallback] createUser 降级");
                return R.fail(503, "用户服务不可用，用户创建失败");
            }

            @Override
            public R<Void> updateUser(Long id, Map<String, Object> user) {
                log.warn("[FeignFallback] updateUser 降级 id={}", id);
                return R.fail(503, "用户服务不可用，用户更新失败");
            }

            @Override
            public R<Void> updateUserStatus(Long id, Integer status) {
                log.warn("[FeignFallback] updateUserStatus 降级 id={} status={}", id, status);
                return R.fail(503, "用户服务不可用，用户状态更新失败");
            }

            @Override
            public R<Void> applyPenalty(Long id, Integer commentBanned, Integer orderBanned, BigDecimal purchaseLimit) {
                log.warn("[FeignFallback] applyPenalty 降级 id={}", id);
                return R.fail(503, "用户服务不可用，处罚操作失败");
            }
        };
    }
}
