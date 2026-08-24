package com.maket.store.controller;

import com.maket.common.result.R;
import com.maket.store.entity.Store;
import com.maket.store.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "商家管理")
@RestController
@RequestMapping("/store")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @Operation(summary = "获取店铺信息")
    @GetMapping("/info/{storeId}")
    public R<Store> getStoreInfo(@PathVariable("storeId") Long storeId) {
        return R.ok(storeService.getStoreInfo(storeId));
    }

    @Operation(summary = "我的店铺")
    @GetMapping("/mine")
    public R<Store> getMyStore() {
        return R.ok(storeService.getMyStore());
    }

    @Operation(summary = "获取当前登录商家的店铺ID")
    @GetMapping("/current-id")
    public R<Long> getCurrentStoreId() {
        Store store = storeService.getMyStore();
        return R.ok(store != null ? store.getId() : null);
    }

    @Operation(summary = "按userId查询店铺ID（登录流程内部调用）")
    @GetMapping("/get-store-id")
    public R<Long> getStoreIdByUserId(@RequestParam("userId") Long userId) {
        Store store = storeService.getStoreByUserId(userId);
        return R.ok(store != null ? store.getId() : null);
    }

    @Operation(summary = "申请开店")
    @PostMapping("/apply")
    public R<Void> applyStore(@RequestBody Store store) {
        storeService.applyStore(store);
        return R.ok();
    }

    @Operation(summary = "更新店铺信息")
    @PutMapping("/update")
    public R<Void> updateStore(@RequestBody Store store) {
        storeService.updateStore(store);
        return R.ok();
    }

    // 说明：商家数据看板已统一迁移至 StoreManageController.getDashboard()（/store/manage/dashboard），
    // 该方法通过 OrderFeign + ProductFeign 获取真实数据，避免重复维护。
}
