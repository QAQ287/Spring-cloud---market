package com.maket.auth.feign;

import com.maket.common.result.R;
import com.maket.auth.feign.fallback.UserFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "maket-user", contextId = "authUserFeign", fallbackFactory = UserFeignFallback.class)
public interface UserFeign {

    @PutMapping("/user/internal/disable")
    R<Void> disable(@RequestParam("userId") Long userId);
}
