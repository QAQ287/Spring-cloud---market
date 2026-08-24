package com.maket.admin.controller;

import com.maket.admin.mapper.SysPermissionMapper;
import com.maket.admin.mapper.SysUserRoleMapper;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RBAC 内部接口 — 供 maket-auth 登录时 Feign 调用
 *
 * 注意：此 Controller 不加 @SaCheckRole 注解，因为是登录流程内部调用，
 * 此时用户尚未完成登录态注入，无法做权限校验。
 */
@Tag(name = "RBAC内部接口")
@RestController
@RequestMapping("/admin/rbac")
@RequiredArgsConstructor
public class RbacController {

    private final SysUserRoleMapper userRoleMapper;
    private final SysPermissionMapper permissionMapper;

    @Operation(summary = "查询用户角色key列表")
    @GetMapping("/role-keys")
    public R<List<String>> getRoleKeysByUserId(@RequestParam("userId") Long userId) {
        return R.ok(userRoleMapper.selectRoleKeysByUserId(userId));
    }

    @Operation(summary = "查询用户权限码列表")
    @GetMapping("/permission-codes")
    public R<List<String>> getPermissionCodesByUserId(@RequestParam("userId") Long userId) {
        // 先查角色 ID，再按角色 ID 查权限码
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        if (roleIds == null || roleIds.isEmpty()) {
            return R.ok(List.of());
        }
        return R.ok(permissionMapper.selectPermissionCodesByRoleIds(roleIds));
    }

    @Operation(summary = "查询用户角色+权限码（一次拿全）")
    @GetMapping("/user-auth")
    public R<Map<String, Object>> getUserAuth(@RequestParam("userId") Long userId) {
        List<String> roleKeys = userRoleMapper.selectRoleKeysByUserId(userId);
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        List<String> permCodes = (roleIds == null || roleIds.isEmpty())
                ? List.of()
                : permissionMapper.selectPermissionCodesByRoleIds(roleIds);
        Map<String, Object> result = new HashMap<>();
        result.put("roles", roleKeys);
        result.put("permissions", permCodes);
        return R.ok(result);
    }
}
