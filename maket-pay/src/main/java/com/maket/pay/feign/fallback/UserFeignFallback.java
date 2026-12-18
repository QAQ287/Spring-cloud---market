package com.maket.pay.feign.fallback;

import com.maket.common.result.R;
import com.maket.pay.feign.UserFeign;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
public class UserFeignFallback implements FallbackFactory<UserFeign> {

    @Override
    public UserFeign create(Throwable cause) {
        log.error("[FeignFallback] UserFeign 调用失败: {}", cause.getMessage());
        return (userId, amount, direction, bizNo, remark) -> R.fail(503, "用户服务不可用，余额变更失败");
    }
}
