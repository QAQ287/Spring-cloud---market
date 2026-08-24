package com.maket.store.controller;

import com.maket.store.entity.StoreApply;
import com.maket.store.entity.StoreViolation;
import com.maket.store.feign.OrderFeign;
import com.maket.store.feign.ProductFeign;
import com.maket.store.service.StoreManageService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商家管理控制器
 */
@Slf4j
@Tag(name = "商家管理")
@RestController
@RequestMapping("/store/manage")
@RequiredArgsConstructor
public class StoreManageController {

    private final StoreManageService manageService;
    private final OrderFeign orderFeign;
    private final ProductFeign productFeign;

    // ==================== 入驻申请 ====================

    @Operation(summary = "提交入驻申请")
    @PostMapping("/apply")
    public R<Void> submitApply(@RequestBody StoreApply apply) {
        manageService.submitApply(apply);
        return R.ok();
    }

    @Operation(summary = "审核入驻申请")
    @PostMapping("/apply/audit/{id}")
    public R<Void> auditApply(
            @PathVariable("id") Long id,
            @RequestParam("status") Integer status,
            @RequestParam("auditor") String auditor,
            @RequestParam(value = "reason", required = false) String reason) {
        manageService.auditApply(id, status, auditor, reason);
        return R.ok();
    }

    @Operation(summary = "获取待审核申请")
    @GetMapping("/apply/pending")
    public R<List<StoreApply>> getPendingApplies() {
        return R.ok(manageService.getPendingApplies());
    }

    @Operation(summary = "获取当前用户的入驻申请")
    @GetMapping("/apply/my")
    public R<StoreApply> getMyApply() {
        return R.ok(manageService.getMyApply());
    }

    @Operation(summary = "获取申请详情")
    @GetMapping("/apply/{id}")
    public R<StoreApply> getApplyById(@PathVariable("id") Long id) {
        return R.ok(manageService.getApplyById(id));
    }

    // ==================== 违规处罚 ====================

    @Operation(summary = "添加违规记录")
    @PostMapping("/violation")
    public R<Void> addViolation(@RequestBody StoreViolation violation) {
        manageService.addViolation(violation);
        return R.ok();
    }

    @Operation(summary = "处理违规")
    @PostMapping("/violation/handle/{id}")
    public R<Void> handleViolation(
            @PathVariable("id") Long id,
            @RequestParam("penalty") String penalty,
            @RequestParam("handler") String handler) {
        manageService.handleViolation(id, penalty, handler);
        return R.ok();
    }

    @Operation(summary = "获取店铺违规记录")
    @GetMapping("/violation/store/{storeId}")
    public R<List<StoreViolation>> getViolationsByStore(@PathVariable("storeId") Long storeId) {
        return R.ok(manageService.getViolationsByStore(storeId));
    }

    @Operation(summary = "获取待处理违规")
    @GetMapping("/violation/pending")
    public R<List<StoreViolation>> getPendingViolations() {
        return R.ok(manageService.getPendingViolations());
    }

    @Operation(summary = "违规列表（分页，管理端）")
    @GetMapping("/violation/list")
    public R<com.maket.common.result.PageResult<StoreViolation>> getViolationList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<StoreViolation> result =
                manageService.getViolationList(page, size, keyword);
        return R.ok(com.maket.common.result.PageResult.of(result));
    }

    @Operation(summary = "撤销违规处罚")
    @PostMapping("/violation/revoke/{id}")
    public R<Void> revokeViolation(
            @PathVariable("id") Long id,
            @RequestParam("handler") String handler) {
        manageService.revokeViolation(id, handler);
        return R.ok();
    }

    // ==================== 管理端商家管理 ====================

    @Operation(summary = "商家列表（管理端）")
    @GetMapping("/list")
    public R<com.maket.common.result.PageResult<com.maket.store.entity.Store>> getStoreList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<com.maket.store.entity.Store> result =
                manageService.getStoreList(page, size, keyword, status);
        return R.ok(com.maket.common.result.PageResult.of(result));
    }

    @Operation(summary = "更新商家状态（管理端）")
    @PutMapping("/status/{storeId}")
    public R<Void> updateStoreStatus(
            @PathVariable Long storeId,
            @RequestParam Integer status,
            @RequestParam(value = "reason", required = false) String reason) {
        manageService.updateStoreStatus(storeId, status, reason);
        return R.ok();
    }

    @Operation(summary = "商家详情（管理端）")
    @GetMapping("/{storeId}")
    public R<com.maket.store.entity.Store> getStoreDetail(@PathVariable Long storeId) {
        return R.ok(manageService.getStoreDetail(storeId));
    }

    // ==================== 商家仪表盘 ====================

    @Operation(summary = "商家仪表盘数据")
    @GetMapping("/dashboard")
    public R<Map<String, Object>> getDashboard() {
        Map<String, Object> data = new HashMap<>();

        // 今日订单数 + 今日营收 + 今日访客 + 转化率（统一按店铺ID过滤，保证数据一致性）
        Long storeId = getCurrentStoreId();
        try {
            R<Map<String, Object>> visitorRes = orderFeign.getTodayVisitorStats(storeId);
            if (visitorRes != null && visitorRes.getData() != null) {
                data.put("todayOrders", visitorRes.getData().getOrDefault("todayOrders", 0L));
                data.put("todayRevenue", visitorRes.getData().getOrDefault("todayRevenue", 0));
                data.put("todayVisitors", visitorRes.getData().getOrDefault("todayVisitors", 0L));
                data.put("conversionRate", visitorRes.getData().getOrDefault("conversionRate", 0.0));
            } else {
                data.put("todayOrders", 0L);
                data.put("todayRevenue", 0);
                data.put("todayVisitors", 0L);
                data.put("conversionRate", 0.0);
            }
        } catch (Exception e) {
            log.warn("获取今日统计失败: {}", e.getMessage());
            data.put("todayOrders", 0L);
            data.put("todayRevenue", 0);
            data.put("todayVisitors", 0L);
            data.put("conversionRate", 0.0);
        }

        // 总订单 + 总营收（按店铺统计，非全平台）
        try {
            R<Map<String, Object>> revenueRes = storeId != null ? orderFeign.getStoreRevenueStats(storeId) : null;
            if (revenueRes != null && revenueRes.getData() != null) {
                data.put("totalOrders", revenueRes.getData().getOrDefault("totalOrders", 0L));
                data.put("totalRevenue", revenueRes.getData().getOrDefault("totalRevenue", 0));
            } else {
                data.put("totalOrders", 0L);
                data.put("totalRevenue", 0);
            }
        } catch (Exception e) {
            log.warn("获取营收统计失败: {}", e.getMessage());
            data.put("totalOrders", 0L);
            data.put("totalRevenue", 0);
        }

        // 商品总数
        try {
            R<Long> productRes = productFeign.getTotalProducts();
            data.put("totalProducts", productRes != null && productRes.getData() != null ? productRes.getData() : 0L);
        } catch (Exception e) {
            log.warn("获取商品统计失败: {}", e.getMessage());
            data.put("totalProducts", 0L);
        }

        // 库存统计（低库存数、售罄数）
        try {
            R<Map<String, Object>> stockRes = productFeign.getStockStats();
            if (stockRes != null && stockRes.getData() != null) {
                data.put("lowStockCount", stockRes.getData().getOrDefault("lowStockCount", 0L));
                data.put("soldOutCount", stockRes.getData().getOrDefault("soldOutCount", 0L));
            } else {
                data.put("lowStockCount", 0L);
                data.put("soldOutCount", 0L);
            }
        } catch (Exception e) {
            log.warn("获取库存统计失败: {}", e.getMessage());
            data.put("lowStockCount", 0L);
            data.put("soldOutCount", 0L);
        }

        return R.ok(data);
    }

    /**
     * 获取当前登录商家的店铺ID
     */
    private Long getCurrentStoreId() {
        try {
            return manageService.getCurrentStoreId();
        } catch (Exception e) {
            log.warn("获取当前店铺ID失败: {}", e.getMessage());
            return null;
        }
    }

    // ==================== 商家仪表盘图表 ====================

    @Operation(summary = "商家仪表盘：近30天销量与营收趋势")
    @GetMapping("/dashboard/sales-trend")
    public R<Map<String, Object>> getSalesTrend(
            @RequestParam(value = "days", defaultValue = "30") Integer days) {
        Long storeId = getCurrentStoreId();
        if (storeId == null) {
            return R.ok(new HashMap<>());
        }
        try {
            return R.ok(orderFeign.getStoreSalesTrend(storeId, days).getData());
        } catch (Exception e) {
            log.warn("获取销量趋势失败: {}", e.getMessage());
            return R.ok(new HashMap<>());
        }
    }

    @Operation(summary = "商家仪表盘：订单状态分布")
    @GetMapping("/dashboard/order-status-dist")
    public R<List<Map<String, Object>>> getOrderStatusDist() {
        Long storeId = getCurrentStoreId();
        if (storeId == null) {
            return R.ok(new java.util.ArrayList<>());
        }
        try {
            return R.ok(orderFeign.getStoreOrderStatusDist(storeId).getData());
        } catch (Exception e) {
            log.warn("获取订单状态分布失败: {}", e.getMessage());
            return R.ok(new java.util.ArrayList<>());
        }
    }

    // ==================== 商家子账号管理 ====================

    @Operation(summary = "子账号列表")
    @GetMapping("/staff/list")
    public R<List<Map<String, Object>>> getStaffList() {
        Long storeId = getCurrentStoreId();
        return R.ok(manageService.getStaffList(storeId));
    }

    @Operation(summary = "创建子账号")
    @PostMapping("/staff/create")
    public R<Void> createStaff(@RequestBody Map<String, Object> params) {
        Long storeId = getCurrentStoreId();
        manageService.createStaff(storeId, params);
        return R.ok();
    }

    @Operation(summary = "更新子账号")
    @PutMapping("/staff/{userId}")
    public R<Void> updateStaff(@PathVariable Long userId, @RequestBody Map<String, Object> params) {
        Long storeId = getCurrentStoreId();
        manageService.updateStaff(storeId, userId, params);
        return R.ok();
    }

    @Operation(summary = "更新子账号状态")
    @PutMapping("/staff/status/{userId}")
    public R<Void> updateStaffStatus(@PathVariable Long userId, @RequestParam Integer status) {
        Long storeId = getCurrentStoreId();
        manageService.updateStaffStatus(storeId, userId, status);
        return R.ok();
    }
}