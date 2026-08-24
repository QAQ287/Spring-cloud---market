package com.maket.admin.feign.fallback;

import com.maket.admin.feign.UserFeign;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证服务 Feign 熔断降级工厂（运营大盘用户统计）
 * <p>
 * 触发场景：maket-auth 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：统计查询返回失败提示，由前端展示降级占位
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class UserFeignFallback implements FallbackFactory<UserFeign> {

    @Override
    public UserFeign create(Throwable cause) {
        log.error("[FeignFallback] UserFeign 调用失败，触发降级: {}", cause.getMessage());
        return new UserFeign() {
            @Override
            public R<Long> getTotalUsers() {
                log.warn("[FeignFallback] getTotalUsers 降级");
                return R.fail(503, "认证服务不可用，用户总数查询失败");
            }

            @Override
            public R<Long> getTodayNewUsers() {
                log.warn("[FeignFallback] getTodayNewUsers 降级");
                return R.fail(503, "认证服务不可用，今日新增查询失败");
            }

            @Override
            public R<List<Map<String, Object>>> getGenderDistribution() {
                log.warn("[FeignFallback] getGenderDistribution 降级");
                return R.fail(503, "认证服务不可用，性别分布查询失败");
            }

            @Override
            public R<List<Map<String, Object>>> getLevelDistribution() {
                log.warn("[FeignFallback] getLevelDistribution 降级");
                return R.fail(503, "认证服务不可用，等级分布查询失败");
            }

            @Override
            public R<Map<String, Object>> getDailyNewUserTrend(int days) {
                log.warn("[FeignFallback] getDailyNewUserTrend 降级 days={}", days);
                return R.fail(503, "认证服务不可用，新增趋势查询失败");
            }

            @Override
            public R<List<Map<String, Object>>> getUserList(int page, int size) {
                log.warn("[FeignFallback] getUserList 降级 page={} size={}", page, size);
                return R.fail(503, "认证服务不可用，用户列表查询失败");
            }
        };
    }
}
