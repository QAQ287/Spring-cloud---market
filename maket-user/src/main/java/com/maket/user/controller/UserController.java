package com.maket.user.controller;

import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.user.entity.UserAddress;
import com.maket.user.entity.UserFavorite;
import com.maket.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 用户控制器
 */
@Tag(name = "用户管理")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ==================== 用户信息 ====================

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/info")
    public R<com.maket.user.entity.User> getCurrentUser() {
        return R.ok(userService.getCurrentUser());
    }

    @Operation(summary = "更新当前用户信息")
    @PutMapping("/info")
    public R<Void> updateUserInfo(@Valid @RequestBody com.maket.user.entity.User user) {
        userService.updateUserInfo(user);
        return R.ok();
    }

    @Operation(summary = "更新手机号")
    @PutMapping("/phone")
    public R<Void> updatePhone(@RequestParam("newPhone") String newPhone,
                               @RequestParam(value = "code", required = false) String code) {
        userService.updatePhone(newPhone, code);
        return R.ok();
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public R<Void> updatePassword(@RequestParam("oldPassword") String oldPassword,
                                  @RequestParam("newPassword") String newPassword) {
        userService.updatePassword(oldPassword, newPassword);
        return R.ok();
    }

    // ==================== 地址管理 ====================

    @Operation(summary = "获取收货地址列表")
    @GetMapping("/address/list")
    public R<List<UserAddress>> getAddressList() {
        return R.ok(userService.getAddressList());
    }

    @Operation(summary = "获取默认地址")
    @GetMapping("/address/default")
    public R<UserAddress> getDefaultAddress() {
        return R.ok(userService.getDefaultAddress());
    }

    @Operation(summary = "添加收货地址")
    @PostMapping("/address")
    public R<Void> addAddress(@Valid @RequestBody UserAddress address) {
        userService.addAddress(address);
        return R.ok();
    }

    @Operation(summary = "更新收货地址")
    @PutMapping("/address")
    public R<Void> updateAddress(@Valid @RequestBody UserAddress address) {
        userService.updateAddress(address);
        return R.ok();
    }

    @Operation(summary = "删除收货地址")
    @DeleteMapping("/address/{id}")
    public R<Void> deleteAddress(@PathVariable("id") Long id) {
        userService.deleteAddress(id);
        return R.ok();
    }

    // ==================== 收藏管理 ====================

    @Operation(summary = "收藏/取消收藏")
    @PostMapping("/favorite/toggle")
    public R<Boolean> toggleFavorite(@RequestParam("productId") Long productId,
                                     @RequestParam(value = "type", defaultValue = "0") Integer type,
                                     @RequestParam(value = "productName", required = false) String productName,
                                     @RequestParam(value = "productImage", required = false) String productImage,
                                     @RequestParam(value = "productPrice", required = false) java.math.BigDecimal productPrice) {
        return R.ok(userService.toggleFavorite(productId, type, productName, productImage, productPrice));
    }

    @Operation(summary = "获取收藏列表")
    @GetMapping("/favorite/list")
    public R<PageResult<UserFavorite>> getFavoriteList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "type", required = false) Integer type) {
        return R.ok(userService.getFavoriteList(page, size, type));
    }

    @Operation(summary = "检查是否已收藏")
    @GetMapping("/favorite/check")
    public R<Boolean> isFavorite(@RequestParam("productId") Long productId) {
        return R.ok(userService.isFavorite(productId));
    }

    // ==================== Admin管理端 ====================

    @Operation(summary = "管理端：用户列表")
    @GetMapping("/admin/list")
    public R<PageResult<com.maket.user.entity.User>> getUserList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return R.ok(userService.getUserList(page, size, keyword));
    }

    @Operation(summary = "管理端：创建用户")
    @PostMapping("/admin")
    public R<Void> adminCreateUser(@RequestBody com.maket.user.entity.User user) {
        userService.adminCreateUser(user);
        return R.ok();
    }

    @Operation(summary = "管理端：更新用户")
    @PutMapping("/admin/{id}")
    public R<Void> adminUpdateUser(@PathVariable Long id, @RequestBody com.maket.user.entity.User user) {
        userService.adminUpdateUser(id, user);
        return R.ok();
    }

    @Operation(summary = "管理端：更新用户状态")
    @PutMapping("/admin/status/{id}")
    public R<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateUserStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "管理端：执行用户处罚")
    @PutMapping("/admin/penalty/{id}")
    public R<Void> applyPenalty(@PathVariable Long id,
                                 @RequestParam(required = false) Integer commentBanned,
                                 @RequestParam(required = false) Integer orderBanned,
                                 @RequestParam(required = false) BigDecimal purchaseLimit) {
        userService.applyPenalty(id, commentBanned, orderBanned, purchaseLimit);
        return R.ok();
    }

    @Operation(summary = "当前用户余额")
    @GetMapping("/balance")
    public R<BigDecimal> getBalance() {
        return R.ok(userService.getMyBalance());
    }

    @Operation(summary = "余额变更（服务间）")
    @PostMapping("/balance/change")
    public R<Void> changeBalance(@RequestParam("userId") Long userId,
                                 @RequestParam("amount") BigDecimal amount,
                                 @RequestParam("direction") int direction,
                                 @RequestParam("bizNo") String bizNo,
                                 @RequestParam(value = "remark", required = false) String remark) {
        userService.changeBalance(userId, amount, direction, bizNo, remark);
        return R.ok();
    }

    @Operation(summary = "注销账号（服务间）")
    @PutMapping("/internal/disable")
    public R<Void> disableAccount(@RequestParam("userId") Long userId) {
        userService.disableAccount(userId);
        return R.ok();
    }
}
