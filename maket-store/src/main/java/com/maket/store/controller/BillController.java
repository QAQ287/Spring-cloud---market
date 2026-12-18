package com.maket.store.controller;

import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import com.maket.store.entity.StoreBill;
import com.maket.store.entity.StoreBillItem;
import com.maket.store.service.BillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 商家对账控制器
 */
@Tag(name = "商家对账")
@RestController
@RequestMapping("/bill")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    @ModelAttribute
    public void requireMerchant() {
        UserContext.requireMerchantOrAdmin();
    }

    @Operation(summary = "生成日结账单")
    @PostMapping("/daily")
    public R<StoreBill> generateDailyBill() {
        Long storeId = UserContext.getStoreId();
        return R.ok(billService.generateDailyBill(storeId));
    }

    @Operation(summary = "生成周结账单")
    @PostMapping("/weekly")
    public R<StoreBill> generateWeeklyBill() {
        Long storeId = UserContext.getStoreId();
        return R.ok(billService.generateWeeklyBill(storeId));
    }

    @Operation(summary = "生成月结账单")
    @PostMapping("/monthly")
    public R<StoreBill> generateMonthlyBill() {
        Long storeId = UserContext.getStoreId();
        return R.ok(billService.generateMonthlyBill(storeId));
    }

    @Operation(summary = "结算账单")
    @PostMapping("/settle/{billId}")
    public R<Void> settleBill(@PathVariable("billId") Long billId) {
        billService.settleBill(billId);
        return R.ok();
    }

    @Operation(summary = "获取账单列表")
    @GetMapping("/list")
    public R<PageResult<StoreBill>> getBillList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "billType", required = false) Integer billType) {
        Long storeId = UserContext.getStoreId();
        return R.ok(billService.getStoreBillList(storeId, billType, page, size));
    }

    @Operation(summary = "获取账单详情")
    @GetMapping("/detail/{billId}")
    public R<StoreBill> getBillDetail(@PathVariable("billId") Long billId) {
        return R.ok(billService.getBillDetail(billId));
    }

    @Operation(summary = "获取账单明细")
    @GetMapping("/items/{billId}")
    public R<List<StoreBillItem>> getBillItems(@PathVariable("billId") Long billId) {
        return R.ok(billService.getBillItems(billId));
    }
}