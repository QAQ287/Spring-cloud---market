package com.maket.auth.feign.fallback;

import com.maket.common.result.R;
import com.maket.auth.feign.UserFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserFeignFallback implements FallbackFactory<UserFeign> {

    @Override
    public UserFeign create(Throwable cause) {
        log.error("[FeignFallback] UserFeign 调用失败: {}", cause.getMessage());
        return userId -> R.fail(503, "用户服务不可用，账号状态未同步");
    }
}
