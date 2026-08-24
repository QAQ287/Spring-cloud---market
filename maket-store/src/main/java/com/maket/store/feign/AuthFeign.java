package com.maket.store.feign;

import com.maket.common.result.R;
import com.maket.store.feign.fallback.AuthFeignFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 认证服务 Feign 客户端
 *
 * 用途：
 * 1. 运营后台审核通过后追加商家角色（addMerchantRole）
 * 2. 商家端创建子账号时，由 store 服务调用 auth 服务创建 t_user 用户（createMerchantStaff）
 * 3. 商家端编辑子账号时同步更新用户昵称/密码（updateMerchantStaff）
 * 4. 商家端子账号列表展示时批量查询用户基础信息（batchGetUserInfo）
 * 配置 fallbackFactory 实现 Sentinel 熔断降级（P1-2）
 */
@FeignClient(name = "maket-auth", fallbackFactory = AuthFeignFallback.class)
public interface AuthFeign {

    /** 追加商家角色（审核通过后调用） */
    @PutMapping("/auth/role/add-merchant/{userId}")
    R<Void> addMerchantRole(@PathVariable("userId") Long userId);

    /** 创建商家子账号用户（userType=1, status=1），返回新用户ID */
    @PostMapping("/auth/merchant-staff/create")
    R<Long> createMerchantStaff(@RequestBody Map<String, Object> params);

    /** 更新商家子账号用户信息（昵称、密码） */
    @PutMapping("/auth/merchant-staff/update/{userId}")
    R<Void> updateMerchantStaff(@PathVariable("userId") Long userId, @RequestBody Map<String, Object> params);

    /** 批量查询用户基础信息（昵称、手机号、状态、创建时间） */
    @PostMapping("/auth/user/batch-info")
    R<Map<Long, Map<String, Object>>> batchGetUserInfo(@RequestBody List<Long> userIds);

    /** 禁用/启用用户（t_user.status），子账号禁用时同步禁用登录能力 */
    @PutMapping("/auth/staff/status/{userId}")
    R<Void> updateUserStatus(@PathVariable("userId") Long userId, @RequestParam("status") Integer status);
}
