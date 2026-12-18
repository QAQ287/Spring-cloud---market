package com.maket.order.controller;

import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import com.maket.order.config.OrderBlockHandlers;
import com.maket.order.dto.CreateOrderDTO;
import com.maket.order.entity.Order;
import com.maket.order.entity.OrderAfterSale;
import com.maket.order.entity.OrderItem;
import com.maket.order.service.OrderService;
import com.maket.order.service.OrderArchiveService;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "订单管理")
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderArchiveService orderArchiveService;

    @Operation(summary = "创建订单")
    @PostMapping("/create")
    @SentinelResource(value = "createOrder", blockHandler = "createOrderBlockHandler", blockHandlerClass = OrderBlockHandlers.class)
    public R<Order> createOrder(@Valid @RequestBody CreateOrderDTO dto) {
        return R.ok(orderService.createOrder(dto));
    }

    @Operation(summary = "取消订单")
    @PostMapping("/cancel/{orderSn}")
    @SentinelResource(value = "cancelOrder", blockHandler = "cancelOrderBlockHandler", blockHandlerClass = OrderBlockHandlers.class)
    public R<Void> cancelOrder(@PathVariable("orderSn") String orderSn, @RequestParam("reason") String reason) {
        orderService.cancelOrder(orderSn, reason);
        return R.ok();
    }

    @Operation(summary = "确认收货")
    @PostMapping("/confirm/{orderSn}")
    public R<Void> confirmReceive(@PathVariable("orderSn") String orderSn) {
        orderService.confirmReceive(orderSn);
        return R.ok();
    }

    @Operation(summary = "支付成功回调")
    @PostMapping("/pay/callback")
    @SentinelResource(value = "payCallback", blockHandler = "payCallbackBlockHandler", blockHandlerClass = OrderBlockHandlers.class)
    public R<Void> payCallback(@RequestParam("orderSn") String orderSn,
                               @RequestParam("paySn") String paySn,
                               @RequestParam("payType") Integer payType) {
        orderService.paySuccess(orderSn, paySn, payType);
        return R.ok();
    }

    @Operation(summary = "订单详情")
    @GetMapping("/detail/{orderSn}")
    public R<Order> getOrderDetail(@PathVariable("orderSn") String orderSn) {
        return R.ok(orderService.getOrderDetail(orderSn));
    }

    @Operation(summary = "支付单读取订单应付金额")
    @GetMapping("/pay-info/{orderSn}")
    public R<Map<String, Object>> getPayInfo(@PathVariable("orderSn") String orderSn) {
        return R.ok(orderService.getPayInfo(orderSn));
    }

    @Operation(summary = "预售定金订单")
    @PostMapping("/presale/deposit")
    public R<Map<String, Object>> createPresaleDeposit(@RequestParam("activityId") Long activityId,
                                                       @RequestParam("productId") Long productId,
                                                       @RequestParam("deposit") java.math.BigDecimal deposit,
                                                       @RequestParam(value = "productName", required = false) String productName) {
        Order order = orderService.createPresaleDeposit(activityId, productId, deposit, productName);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("id", order.getId());
        data.put("orderSn", order.getOrderSn());
        return R.ok(data);
    }

    @Operation(summary = "预售尾款待支付")
    @PostMapping("/presale/final")
    public R<Void> openFinalPayment(@RequestParam("orderId") Long orderId,
                                    @RequestParam("activityId") Long activityId,
                                    @RequestParam("finalAmount") java.math.BigDecimal finalAmount) {
        orderService.openFinalPayment(orderId, activityId, finalAmount);
        return R.ok();
    }

    @Operation(summary = "订单明细")
    @GetMapping("/items/{orderSn}")
    public R<List<OrderItem>> getOrderItems(@PathVariable("orderSn") String orderSn) {
        return R.ok(orderService.getOrderItems(orderSn));
    }

    @Operation(summary = "用户订单列表")
    @GetMapping("/list")
    public R<PageResult<Order>> getUserOrderList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "status", required = false) Integer status) {
        return R.ok(orderService.getUserOrderList(page, size, status));
    }

    @Operation(summary = "订单统计")
    @GetMapping("/stats")
    public R<Map<String, Long>> getOrderStats() {
        return R.ok(orderService.getOrderStats(UserContext.requireUserId()));
    }

    // ==================== 商家端 ====================

    @Operation(summary = "商家订单列表")
    @GetMapping("/store/list")
    public R<PageResult<Order>> getStoreOrderList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "status", required = false) Integer status) {
        Long storeId = UserContext.getStoreId();
        return R.ok(orderService.getStoreOrderList(page, size, status, storeId));
    }

    @Operation(summary = "商家发货")
    @PostMapping("/delivery/{orderSn}")
    public R<Void> delivery(@PathVariable("orderSn") String orderSn,
                             @RequestParam("expressCompany") String expressCompany,
                             @RequestParam("expressNo") String expressNo) {
        Long storeId = UserContext.getStoreId();
        orderService.delivery(orderSn, expressCompany, expressNo, storeId);
        return R.ok();
    }

    // ==================== 售后 ====================

    @Operation(summary = "申请售后")
    @PostMapping("/after-sale/apply")
    public R<Void> applyAfterSale(@RequestBody OrderAfterSale afterSale) {
        orderService.applyAfterSale(afterSale);
        return R.ok();
    }

    @Operation(summary = "商家售后列表")
    @GetMapping("/store/after-sale/list")
    public R<PageResult<OrderAfterSale>> getStoreAfterSaleList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "status", required = false) Integer status) {
        Long storeId = UserContext.getStoreId();
        return R.ok(orderService.getStoreAfterSaleList(page, size, status, storeId));
    }

    @Operation(summary = "商家审核售后")
    @PostMapping("/store/after-sale/audit/{id}")
    public R<Void> auditAfterSale(@PathVariable("id") Long id,
                                   @RequestParam("status") Integer action,
                                   @RequestParam("reason") String reason) {
        Long storeId = UserContext.getStoreId();
        orderService.auditAfterSale(id, storeId, action, reason);
        return R.ok();
    }

    // ==================== 统计接口（运营后台调用） ====================

    @Operation(summary = "总订单数")
    @GetMapping("/stats/total")
    public R<Long> getTotalOrders() {
        return R.ok(orderService.getTotalOrders());
    }

    @Operation(summary = "今日订单统计")
    @GetMapping("/stats/today")
    public R<Map<String, Object>> getTodayOrderStats() {
        return R.ok(orderService.getTodayOrderStats());
    }

    @Operation(summary = "营收统计")
    @GetMapping("/stats/revenue")
    public R<Map<String, Object>> getRevenueStats() {
        return R.ok(orderService.getRevenueStats());
    }

    @Operation(summary = "全平台近N天每日订单与营收趋势（供运营大盘使用）")
    @GetMapping("/stats/platform-trend")
    public R<Map<String, Object>> getPlatformSalesTrend(
            @RequestParam(value = "days", defaultValue = "30") Integer days) {
        return R.ok(orderService.getPlatformSalesTrend(days));
    }

    @Operation(summary = "全平台支付方式分布（供运营大盘使用）")
    @GetMapping("/stats/pay-type-dist")
    public R<List<Map<String, Object>>> getPayTypeDistribution() {
        return R.ok(orderService.getPayTypeDistribution());
    }

    @Operation(summary = "按店铺+时间区间汇总订单数据（供商家账单生成使用）")
    @GetMapping("/stats/store-summary")
    public R<Map<String, Object>> getStoreSummaryByDateRange(
            @RequestParam("storeId") Long storeId,
            @RequestParam("startTime") String startTime,
            @RequestParam("endTime") String endTime) {
        // 安全检查：如果请求来自网关（商家直接访问），强制使用登录店铺ID
        Long contextStoreId = UserContext.getStoreId();
        if (contextStoreId != null) {
            storeId = contextStoreId;
        }
        java.time.LocalDateTime start = java.time.LocalDateTime.parse(startTime);
        java.time.LocalDateTime end = java.time.LocalDateTime.parse(endTime);
        return R.ok(orderService.getStoreSummaryByDateRange(storeId, start, end));
    }

    @Operation(summary = "今日访客统计（基于今日下单独立用户数）")
    @GetMapping("/stats/visitors")
    public R<Map<String, Object>> getTodayVisitorStats(
            @RequestParam(value = "storeId", required = false) Long storeId) {
        // 安全检查：如果请求来自网关（商家直接访问），强制使用登录店铺ID
        Long contextStoreId = UserContext.getStoreId();
        if (contextStoreId != null) {
            storeId = contextStoreId;
        }
        return R.ok(orderService.getTodayVisitorStats(storeId));
    }

    @Operation(summary = "商家仪表盘：近N天每日销量与营收")
    @GetMapping("/stats/sales-trend")
    public R<Map<String, Object>> getStoreSalesTrend(
            @RequestParam("storeId") Long storeId,
            @RequestParam(value = "days", defaultValue = "30") Integer days) {
        // 安全检查：如果请求来自网关（商家直接访问），强制使用登录店铺ID
        Long contextStoreId = UserContext.getStoreId();
        if (contextStoreId != null) {
            storeId = contextStoreId;
        }
        return R.ok(orderService.getStoreSalesTrend(storeId, days));
    }

    @Operation(summary = "商家仪表盘：订单状态分布")
    @GetMapping("/stats/order-status-dist")
    public R<List<Map<String, Object>>> getStoreOrderStatusDist(
            @RequestParam("storeId") Long storeId) {
        // 安全检查：如果请求来自网关（商家直接访问），强制使用登录店铺ID
        Long contextStoreId = UserContext.getStoreId();
        if (contextStoreId != null) {
            storeId = contextStoreId;
        }
        return R.ok(orderService.getStoreOrderStatusDist(storeId));
    }

    @Operation(summary = "按店铺统计总订单数与总营收")
    @GetMapping("/stats/store-revenue")
    public R<Map<String, Object>> getStoreRevenueStats(@RequestParam("storeId") Long storeId) {
        // 安全检查：如果请求来自网关（商家直接访问），强制使用登录店铺ID
        Long contextStoreId = UserContext.getStoreId();
        if (contextStoreId != null) {
            storeId = contextStoreId;
        }
        return R.ok(orderService.getStoreRevenueStats(storeId));
    }

    @Operation(summary = "商家结算对账")
    @GetMapping("/store/reconciliation")
    public R<PageResult<Map<String, Object>>> getStoreReconciliation(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "status", required = false) String status) {
        // 商家端直接访问，强制使用登录店铺ID
        Long storeId = UserContext.requireStoreId();
        return R.ok(orderService.getStoreReconciliation(storeId, page, size, startDate, endDate, status));
    }

    // ==================== 订单归档（管理端） ====================

    @Operation(summary = "手动触发订单归档（将已完结/取消超过保留期的订单迁移到历史表）")
    @PostMapping("/archive/run")
    public R<Map<String, Object>> triggerArchive() {
        int archived = orderArchiveService.archiveExpiredOrders();
        return R.ok(Map.of("archived", archived));
    }
}
