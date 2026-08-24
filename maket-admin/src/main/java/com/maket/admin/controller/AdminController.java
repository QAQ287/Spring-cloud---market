package com.maket.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.maket.admin.entity.SysConfig;
import com.maket.admin.entity.SysMenu;
import com.maket.admin.entity.SysPermission;
import com.maket.admin.entity.SysRole;
import com.maket.admin.service.AdminService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营后台管理 Controller
 *
 * AAA 方案权限校验：
 * - 类级别：任意运营角色可访问（super_admin/operator/risk_officer/cs_admin + 兜底 admin）
 * - 方法级别：敏感写操作（角色/菜单/配置/权限分配）覆盖为只允许 super_admin + admin
 *
 * 注意：兼容期保留 "admin" 兜底角色，避免现有运营账号被锁。
 *      数据初始化后给现有账号分配 super_admin，即可移除 "admin"。
 */
@Tag(name = "运营后台管理")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@SaCheckRole(value = {"super_admin", "operator", "risk_officer", "cs_admin", "admin"}, mode = SaMode.OR)
public class AdminController {

    private final AdminService adminService;

    // ==================== 运营大盘 ====================

    @Operation(summary = "运营大盘图表数据（真数据聚合）")
    @GetMapping("/dashboard/charts")
    public R<Map<String, Object>> getDashboardCharts() {
        return R.ok(adminService.getDashboardCharts());
    }

    // ==================== 当前用户信息 ====================
    @Operation(summary = "获取当前登录用户的角色列表")
    @GetMapping("/user/info")
    public R<Map<String, Object>> getCurrentUserInfo() {
        Map<String, Object> info = new HashMap<>();
        Long userId = StpUtil.getLoginIdAsLong();
        // 直接查 DB 获取角色（不依赖 Sa-Token session，避免 session 未同步导致角色为空）
        List<String> roles = adminService.getRoleKeysByUserId(userId);
        if (roles == null || roles.isEmpty()) {
            // 兜底：DB 查不到时用 session 里的，再不行给 admin
            roles = StpUtil.getRoleList();
            if (roles == null || roles.isEmpty()) {
                roles = List.of("admin");
            }
        }
        info.put("roles", roles);
        info.put("userId", userId);
        return R.ok(info);
    }

    // ==================== 角色管理 ====================
    @Operation(summary = "角色列表")
    @GetMapping("/role/list")
    public R<PageResult<SysRole>> getRoleList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return R.ok(adminService.getRoleList(page, size));
    }

    @Operation(summary = "创建角色")
    @PostMapping("/role")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> createRole(@RequestBody SysRole role) {
        adminService.createRole(role);
        return R.ok();
    }

    @Operation(summary = "更新角色")
    @PutMapping("/role")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> updateRole(@RequestBody SysRole role) {
        adminService.updateRole(role);
        return R.ok();
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("/role/{id}")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> deleteRole(@PathVariable("id") Long id) {
        adminService.deleteRole(id);
        return R.ok();
    }

    @Operation(summary = "全部角色（下拉用，不分页）")
    @GetMapping("/role/all")
    public R<List<SysRole>> getAllRoles() {
        return R.ok(adminService.getAllRoles());
    }

    @Operation(summary = "权限点列表")
    @GetMapping("/permission/list")
    public R<List<SysPermission>> getPermissionList() {
        return R.ok(adminService.getPermissionList());
    }

    @Operation(summary = "查询角色已分配的权限ID")
    @GetMapping("/role/permissions/{roleId}")
    public R<List<Long>> getRolePermissionIds(@PathVariable("roleId") Long roleId) {
        return R.ok(adminService.getRolePermissionIds(roleId));
    }

    @Operation(summary = "分配角色权限（全量覆盖）")
    @PostMapping("/role/permissions/{roleId}")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> assignRolePermissions(@PathVariable("roleId") Long roleId,
                                          @RequestBody Map<String, List<Long>> body) {
        adminService.assignRolePermissions(roleId, body.get("permissionIds"));
        return R.ok();
    }

    @Operation(summary = "查询用户已分配的角色ID")
    @GetMapping("/user/roles/{userId}")
    public R<List<Long>> getUserRoleIds(@PathVariable("userId") Long userId) {
        return R.ok(adminService.getUserRoleIds(userId));
    }

    @Operation(summary = "给用户分配角色（全量覆盖）")
    @PostMapping("/user/roles/{userId}")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> assignUserRoles(@PathVariable("userId") Long userId,
                                    @RequestBody Map<String, List<Long>> body) {
        adminService.assignUserRoles(userId, body.get("roleIds"));
        return R.ok();
    }

    // ==================== 菜单管理 ====================
    @Operation(summary = "菜单列表")
    @GetMapping("/menu/list")
    public R<List<SysMenu>> getMenuList() {
        return R.ok(adminService.getMenuList());
    }

    @Operation(summary = "创建菜单")
    @PostMapping("/menu")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> createMenu(@RequestBody SysMenu menu) {
        adminService.createMenu(menu);
        return R.ok();
    }

    @Operation(summary = "更新菜单")
    @PutMapping("/menu")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> updateMenu(@RequestBody SysMenu menu) {
        adminService.updateMenu(menu);
        return R.ok();
    }

    @Operation(summary = "删除菜单")
    @DeleteMapping("/menu/{id}")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> deleteMenu(@PathVariable("id") Long id) {
        adminService.deleteMenu(id);
        return R.ok();
    }

    // ==================== 配置中心 ====================
    @Operation(summary = "配置列表")
    @GetMapping("/config/list")
    public R<List<SysConfig>> getConfigList(@RequestParam(value = "configType", required = false) String configType) {
        return R.ok(adminService.getConfigList(configType));
    }

    @Operation(summary = "获取配置值")
    @GetMapping("/config/{key}")
    public R<String> getConfigValue(@PathVariable("key") String key) {
        return R.ok(adminService.getConfigValue(key));
    }

    @Operation(summary = "保存配置")
    @PostMapping("/config")
    @SaCheckRole(value = {"super_admin", "admin"}, mode = SaMode.OR)
    public R<Void> saveConfig(@RequestBody SysConfig config) {
        adminService.saveConfig(config);
        return R.ok();
    }

    // ==================== 数据大盘 ====================
    @Operation(summary = "运营大盘数据")
    @GetMapping("/dashboard")
    public R<Map<String, Object>> getDashboardData() {
        return R.ok(adminService.getDashboardData());
    }
}
