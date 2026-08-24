package com.maket.admin.feign.fallback;

import com.maket.admin.feign.BehaviorFeign;
import com.maket.common.result.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户行为服务 Feign 熔断降级工厂（运营大盘流量统计）
 * <p>
 * 触发场景：maket-user 服务不可用 / 调用超时 / 熔断器打开
 * 降级策略：统计查询返回失败提示，由前端展示降级占位
 * 注意：降级逻辑严禁再调 Feign，避免循环嵌套
 */
@Slf4j
@Component
public class BehaviorFeignFallback implements FallbackFactory<BehaviorFeign> {

    @Override
    public BehaviorFeign create(Throwable cause) {
        log.error("[FeignFallback] BehaviorFeign 调用失败，触发降级: {}", cause.getMessage());
        return new BehaviorFeign() {
            @Override
            public R<Map<String, Object>> getTodayTraffic() {
                log.warn("[FeignFallback] getTodayTraffic 降级");
                return R.fail(503, "用户服务不可用，今日流量查询失败");
            }

            @Override
            public R<Map<String, Object>> getBehaviorStats(int days) {
                log.warn("[FeignFallback] getBehaviorStats 降级 days={}", days);
                return R.fail(503, "用户服务不可用，行为统计查询失败");
            }
        };
    }
}
