package com.maket.marketing.feign;

import com.maket.common.result.R;
import com.maket.marketing.feign.fallback.UserFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@FeignClient(name = "maket-user", contextId = "marketingUserFeign", fallbackFactory = UserFeignFallback.class)
public interface UserFeign {

    @PostMapping("/user/balance/change")
    R<Void> changeBalance(@RequestParam("userId") Long userId,
                          @RequestParam("amount") BigDecimal amount,
                          @RequestParam("direction") int direction,
                          @RequestParam("bizNo") String bizNo,
                          @RequestParam(value = "remark", required = false) String remark);
}
