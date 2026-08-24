package com.maket.admin.feign;

import com.maket.admin.feign.fallback.StaffFeignFallback;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 员工管理 Feign — 调用 maket-auth 的员工账号管理接口
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-auth", contextId = "admin-staffFeign", fallbackFactory = StaffFeignFallback.class)
public interface StaffFeign {

    /** 创建员工账号（待激活状态） */
    @PostMapping("/auth/staff/create")
    R<Map<String, Object>> createStaff(@RequestBody Map<String, Object> params);

    /** 员工列表 */
    @GetMapping("/auth/staff/list")
    R<PageResult<Map<String, Object>>> getStaffList(
            @RequestParam("page") int page,
            @RequestParam("size") int size,
            @RequestParam(value = "keyword", required = false) String keyword);

    /** 激活员工账号（Token + 手机号验证 → 设置密码） */
    @PostMapping("/auth/staff/activate")
    R<Void> activateStaff(@RequestBody Map<String, Object> params);

    /** 禁用/启用员工 */
    @PutMapping("/auth/staff/status/{userId}")
    R<Void> updateStaffStatus(@PathVariable Long userId, @RequestParam Integer status);

    /** 重置员工激活（重新生成Token） */
    @PutMapping("/auth/staff/reset-activation/{userId}")
    R<Map<String, Object>> resetActivation(@PathVariable Long userId);
}
