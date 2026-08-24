package com.maket.auth.feign;

import com.maket.auth.feign.fallback.AdminRbacFeignFallback;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 运营端 RBAC Feign 客户端 — 调用 maket-admin 服务的角色/权限查询接口
 *
 * 用途：登录时查询运营用户的真实角色（t_sys_user_role），注入 Sa-Token。
 * 说明：admin 服务连 maket_admin 库，auth 服务连 maket_user 库，跨库不共享。
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-admin", contextId = "auth-adminRbacFeign", fallbackFactory = AdminRbacFeignFallback.class)
public interface AdminRbacFeign {

    /**
     * 查询用户的角色 key 列表（用于登录时 StpUtil.grantRole）
     */
    @GetMapping("/admin/rbac/role-keys")
    R<List<String>> getRoleKeysByUserId(@RequestParam("userId") Long userId);

    /**
     * 查询用户的权限码列表（B 方案时启用）
     */
    @GetMapping("/admin/rbac/permission-codes")
    R<List<String>> getPermissionCodesByUserId(@RequestParam("userId") Long userId);

    /**
     * 一次调用拿全角色 + 权限码
     */
    @GetMapping("/admin/rbac/user-auth")
    R<Map<String, Object>> getUserAuth(@RequestParam("userId") Long userId);
}
