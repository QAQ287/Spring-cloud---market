package com.maket.admin.feign;

import com.maket.admin.feign.fallback.UserManageFeignFallback;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 用户管理服务Feign客户端（maket-user服务）
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-user", contextId = "userManageFeign", fallbackFactory = UserManageFeignFallback.class)
public interface UserManageFeign {

    @GetMapping("/user/admin/list")
    R<PageResult<Map<String, Object>>> getUserList(@RequestParam int page,
                                                   @RequestParam int size,
                                                   @RequestParam(required = false) String keyword);

    @PostMapping("/user/admin")
    R<Void> createUser(@RequestBody Map<String, Object> user);

    @PutMapping("/user/admin/{id}")
    R<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> user);

    @PutMapping("/user/admin/status/{id}")
    R<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status);

    @PutMapping("/user/admin/penalty/{id}")
    R<Void> applyPenalty(@PathVariable Long id,
                         @RequestParam(required = false) Integer commentBanned,
                         @RequestParam(required = false) Integer orderBanned,
                         @RequestParam(required = false) BigDecimal purchaseLimit);
}
