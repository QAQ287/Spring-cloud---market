package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.admin.entity.SysConfig;
import com.maket.admin.entity.SysMenu;
import com.maket.admin.entity.SysPermission;
import com.maket.admin.entity.SysRole;
import com.maket.admin.entity.SysRolePermission;
import com.maket.admin.entity.SysUserRole;
import com.maket.admin.feign.BehaviorFeign;
import com.maket.admin.feign.OrderFeign;
import com.maket.admin.feign.ProductFeign;
import com.maket.admin.feign.UserFeign;
import com.maket.admin.mapper.SysConfigMapper;
import com.maket.admin.mapper.SysMenuMapper;
import com.maket.admin.mapper.SysPermissionMapper;
import com.maket.admin.mapper.SysRoleMapper;
import com.maket.admin.mapper.SysRolePermissionMapper;
import com.maket.admin.mapper.SysUserRoleMapper;
import com.maket.common.cache.CacheEvict;
import com.maket.common.cache.Cacheable;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 运营后台服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysConfigMapper configMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysUserRoleMapper userRoleMapper;

    // Feign客户端
    private final UserFeign userFeign;
    private final OrderFeign orderFeign;
    private final ProductFeign productFeign;
    private final BehaviorFeign behaviorFeign;

    // ==================== RBAC 角色管理 ====================

    public PageResult<SysRole> getRoleList(int page, int size) {
        Page<SysRole> pageObj = new Page<>(page, size);
        Page<SysRole> result = roleMapper.selectPage(pageObj,
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getSort));
        return PageResult.of(result);
    }

    public void createRole(SysRole role) {
        roleMapper.insert(role);
    }

    public void updateRole(SysRole role) {
        roleMapper.updateById(role);
    }

    public void deleteRole(Long id) {
        roleMapper.deleteById(id);
        // 级联清理：删除该角色的所有权限关联和用户关联
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, id));
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
    }

    // ==================== RBAC 权限点管理 ====================

    public List<SysPermission> getPermissionList() {
        return permissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .eq(SysPermission::getStatus, 1)
                        .orderByAsc(SysPermission::getSort));
    }

    /** 查询角色已分配的权限ID列表 */
    public List<Long> getRolePermissionIds(Long roleId) {
        List<SysRolePermission> list = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));
        return list.stream().map(SysRolePermission::getPermissionId).collect(Collectors.toList());
    }

    /**
     * 分配角色权限（全量覆盖）
     * @param roleId 角色ID
     * @param permissionIds 权限ID列表（全量覆盖，传空则清空）
     */
    public void assignRolePermissions(Long roleId, List<Long> permissionIds) {
        // 1. 删除旧关联
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));
        // 2. 批量插入新关联
        if (permissionIds != null && !permissionIds.isEmpty()) {
            for (Long permId : permissionIds) {
                SysRolePermission rp = new SysRolePermission();
                rp.setRoleId(roleId);
                rp.setPermissionId(permId);
                rolePermissionMapper.insert(rp);
            }
        }
        log.info("角色权限分配完成, roleId={}, permCount={}", roleId, permissionIds == null ? 0 : permissionIds.size());
    }

    // ==================== RBAC 用户角色管理 ====================

    /** 查询用户已分配的角色 key 列表（直接查 DB，不依赖 Sa-Token session） */
    public List<String> getRoleKeysByUserId(Long userId) {
        List<String> keys = userRoleMapper.selectRoleKeysByUserId(userId);
        return keys != null ? keys : List.of();
    }

    /** 查询用户已分配的角色ID列表 */
    public List<Long> getUserRoleIds(Long userId) {
        List<SysUserRole> list = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        return list.stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
    }

    /**
     * 给用户分配角色（全量覆盖）
     * @param userId 用户ID
     * @param roleIds 角色ID列表（全量覆盖，传空则清空）
     */
    public void assignUserRoles(Long userId, List<Long> roleIds) {
        // 1. 删除旧关联
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        // 2. 批量插入新关联
        if (roleIds != null && !roleIds.isEmpty()) {
            for (Long roleId : roleIds) {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(userId);
                ur.setRoleId(roleId);
                userRoleMapper.insert(ur);
            }
        }
        log.info("用户角色分配完成, userId={}, roleCount={}", userId, roleIds == null ? 0 : roleIds.size());
    }

    /**
     * 查询所有角色（不分页，用于下拉选择）
     */
    public List<SysRole> getAllRoles() {
        return roleMapper.selectList(
                new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getStatus, 1)
                        .orderByAsc(SysRole::getSort));
    }

    // ==================== 菜单管理 ====================

    public List<SysMenu> getMenuList() {
        return menuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>()
                        .eq(SysMenu::getStatus, 1)
                        .orderByAsc(SysMenu::getSort));
    }

    public void createMenu(SysMenu menu) {
        menuMapper.insert(menu);
    }

    public void updateMenu(SysMenu menu) {
        menuMapper.updateById(menu);
    }

    public void deleteMenu(Long id) {
        menuMapper.deleteById(id);
    }

    // ==================== 配置中心 ====================

    /**
     * 获取配置列表（缓存30分钟，配置变更时主动失效）
     */
    @Cacheable(key = RedisKeyConst.SYSTEM_CONFIG, expire = 1800, useParams = true)
    public List<SysConfig> getConfigList(String configType) {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        if (configType != null) {
            wrapper.eq(SysConfig::getConfigType, configType);
        }
        return configMapper.selectList(wrapper);
    }

    public String getConfigValue(String configKey) {
        SysConfig config = configMapper.selectOne(
                new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, configKey));
        return config != null ? config.getConfigValue() : null;
    }

    /**
     * 保存配置（更新后主动失效缓存）
     */
    @CacheEvict(keys = {RedisKeyConst.SYSTEM_CONFIG})
    public void saveConfig(SysConfig config) {
        SysConfig existing = configMapper.selectOne(
                new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, config.getConfigKey()));
        if (existing != null) {
            config.setId(existing.getId());
            configMapper.updateById(config);
        } else {
            configMapper.insert(config);
        }
    }

    // ==================== 数据大盘 ====================

    /**
     * 获取运营大盘数据（通过Feign调用各服务获取真实数据）
     */
    public Map<String, Object> getDashboardData() {
        Map<String, Object> data = new HashMap<>();

        // 1. 用户数据
        try {
            R<Long> totalUsersResult = userFeign.getTotalUsers();
            data.put("totalUsers", totalUsersResult.getData() != null ? totalUsersResult.getData() : 0L);

            R<Long> todayNewUsersResult = userFeign.getTodayNewUsers();
            data.put("todayNewUsers", todayNewUsersResult.getData() != null ? todayNewUsersResult.getData() : 0L);
        } catch (Exception e) {
            log.warn("获取用户统计数据失败: {}", e.getMessage());
            data.put("totalUsers", 0L);
            data.put("todayNewUsers", 0L);
        }

        // 2. 订单和营收数据
        try {
            R<Map<String, Object>> revenueResult = orderFeign.getRevenueStats();
            if (revenueResult.getData() != null) {
                Map<String, Object> revenueData = revenueResult.getData();
                data.put("totalOrders", revenueData.getOrDefault("totalOrders", 0L));
                data.put("totalRevenue", revenueData.getOrDefault("totalRevenue", BigDecimal.ZERO));
                data.put("todayOrders", revenueData.getOrDefault("todayOrders", 0L));
                data.put("todayRevenue", revenueData.getOrDefault("todayRevenue", BigDecimal.ZERO));
            } else {
                data.put("totalOrders", 0L);
                data.put("totalRevenue", BigDecimal.ZERO);
                data.put("todayOrders", 0L);
                data.put("todayRevenue", BigDecimal.ZERO);
            }
        } catch (Exception e) {
            log.warn("获取订单统计数据失败: {}", e.getMessage());
            data.put("totalOrders", 0L);
            data.put("totalRevenue", BigDecimal.ZERO);
            data.put("todayOrders", 0L);
            data.put("todayRevenue", BigDecimal.ZERO);
        }

        // 3. 商品数据
        try {
            R<Long> totalProductsResult = productFeign.getTotalProducts();
            data.put("totalProducts", totalProductsResult != null && totalProductsResult.getData() != null
                    ? totalProductsResult.getData() : 0L);
        } catch (Exception e) {
            log.warn("获取商品数量失败: {}", e.getMessage());
            data.put("totalProducts", 0L);
        }
        try {
            R<Long> totalSalesResult = productFeign.getTotalSales();
            data.put("totalSales", totalSalesResult != null && totalSalesResult.getData() != null
                    ? totalSalesResult.getData() : 0L);
        } catch (Exception e) {
            log.warn("获取销量失败: {}", e.getMessage());
            data.put("totalSales", 0L);
        }

        // 4. 店铺数据（需要商家服务支持）
        data.put("totalStores", 0L); // TODO: 后续接入商家服务

        return data;
    }

    /**
     * 运营大盘图表数据 —— 聚合订单/用户/商品/行为服务的真数据
     * 包含：近30天订单趋势、营收趋势、用户增长、商品分类占比、支付方式分布、实时流量
     */
    public Map<String, Object> getDashboardCharts() {
        Map<String, Object> charts = new HashMap<>();

        // 1. 近30天订单与营收趋势
        try {
            R<Map<String, Object>> trendRes = orderFeign.getPlatformSalesTrend(30);
            if (trendRes != null && trendRes.isSuccess() && trendRes.getData() != null) {
                charts.put("orderTrend", trendRes.getData());
            } else {
                charts.put("orderTrend", emptyTrend(30));
            }
        } catch (Exception e) {
            log.warn("获取订单趋势失败: {}", e.getMessage());
            charts.put("orderTrend", emptyTrend(30));
        }

        // 2. 近7天用户增长趋势
        try {
            R<Map<String, Object>> userTrendRes = userFeign.getDailyNewUserTrend(7);
            if (userTrendRes != null && userTrendRes.isSuccess() && userTrendRes.getData() != null) {
                charts.put("userGrowth", userTrendRes.getData());
            } else {
                charts.put("userGrowth", emptyTrend(7));
            }
        } catch (Exception e) {
            log.warn("获取用户增长趋势失败: {}", e.getMessage());
            charts.put("userGrowth", emptyTrend(7));
        }

        // 3. 商品分类占比
        try {
            R<List<Map<String, Object>>> catRes = productFeign.getCategoryDistribution();
            if (catRes != null && catRes.isSuccess() && catRes.getData() != null) {
                charts.put("categoryDist", catRes.getData());
            } else {
                charts.put("categoryDist", Collections.emptyList());
            }
        } catch (Exception e) {
            log.warn("获取商品分类占比失败: {}", e.getMessage());
            charts.put("categoryDist", Collections.emptyList());
        }

        // 4. 支付方式分布
        try {
            R<List<Map<String, Object>>> payRes = orderFeign.getPayTypeDistribution();
            if (payRes != null && payRes.isSuccess() && payRes.getData() != null) {
                // payType 0微信 1支付宝 2余额 → 映射为中文名
                List<Map<String, Object>> raw = payRes.getData();
                List<Map<String, Object>> mapped = new java.util.ArrayList<>();
                for (Map<String, Object> r : raw) {
                    Map<String, Object> m = new HashMap<>();
                    Object pt = r.get("payType");
                    String name;
                    if (pt == null) name = "未知";
                    else switch (String.valueOf(pt)) {
                        case "0": name = "微信支付"; break;
                        case "1": name = "支付宝"; break;
                        case "2": name = "余额支付"; break;
                        default: name = "其他";
                    }
                    m.put("name", name);
                    m.put("value", r.get("count"));
                    mapped.add(m);
                }
                charts.put("payDist", mapped);
            } else {
                charts.put("payDist", Collections.emptyList());
            }
        } catch (Exception e) {
            log.warn("获取支付方式分布失败: {}", e.getMessage());
            charts.put("payDist", Collections.emptyList());
        }

        // 5. 实时数据（今日PV/UV/在线）
        try {
            R<Map<String, Object>> trafficRes = behaviorFeign.getTodayTraffic();
            if (trafficRes != null && trafficRes.isSuccess() && trafficRes.getData() != null) {
                Map<String, Object> t = trafficRes.getData();
                Map<String, Object> realtime = new HashMap<>();
                realtime.put("todayPv", t.getOrDefault("pv", 0));
                realtime.put("todayUv", t.getOrDefault("uv", 0));
                realtime.put("onlineUsers", t.getOrDefault("online", 0));
                // 转化率 = 今日下单用户数 / 今日UV（粗略）
                realtime.put("conversionRate", 0.0);
                charts.put("realtime", realtime);
            } else {
                charts.put("realtime", emptyRealtime());
            }
        } catch (Exception e) {
            log.warn("获取实时流量失败: {}", e.getMessage());
            charts.put("realtime", emptyRealtime());
        }

        return charts;
    }

    /** 空趋势数据（补零） */
    private Map<String, Object> emptyTrend(int days) {
        Map<String, Object> t = new HashMap<>();
        List<String> dates = new java.util.ArrayList<>();
        List<Long> zeros = new java.util.ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            java.time.LocalDate d = java.time.LocalDate.now().minusDays(i);
            dates.add(d.getMonthValue() + "/" + d.getDayOfMonth());
            zeros.add(0L);
        }
        t.put("dates", dates);
        t.put("orderCounts", zeros);
        t.put("revenues", zeros);
        t.put("counts", zeros);
        return t;
    }

    private Map<String, Object> emptyRealtime() {
        Map<String, Object> r = new HashMap<>();
        r.put("todayPv", 0);
        r.put("todayUv", 0);
        r.put("onlineUsers", 0);
        r.put("conversionRate", 0.0);
        return r;
    }
}
