package com.maket.cart.controller;

import com.maket.cart.dto.CartItem;
import com.maket.cart.service.CartService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "购物车管理")
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @Operation(summary = "下单后移除已购买商品")
    @PostMapping("/internal/remove")
    public R<Void> removeAfterOrder(@RequestParam("userId") Long userId, @RequestBody List<Long> skuIds) {
        cartService.removeAfterOrder(userId, skuIds);
        return R.ok();
    }

    @Operation(summary = "添加到购物车")
    @PostMapping("/add")
    public R<Void> addToCart(@Valid @RequestBody CartItem item) {
        cartService.addToCart(item);
        return R.ok();
    }

    @Operation(summary = "更新数量")
    @PutMapping("/update/{skuId}")
    public R<Void> updateQuantity(@PathVariable("skuId") Long skuId, @RequestParam(value = "quantity") Integer quantity) {
        cartService.updateQuantity(skuId, quantity);
        return R.ok();
    }

    @Operation(summary = "删除商品")
    @DeleteMapping("/remove")
    public R<Void> removeFromCart(@RequestBody List<Long> skuIds) {
        cartService.removeFromCart(skuIds);
        return R.ok();
    }

    @Operation(summary = "购物车列表")
    @GetMapping("/list")
    public R<List<CartItem>> getCartList() {
        return R.ok(cartService.getCartList());
    }

    @Operation(summary = "选中/取消选中")
    @PutMapping("/select/{skuId}")
    public R<Void> toggleSelected(@PathVariable("skuId") Long skuId, @RequestParam(value = "selected") Boolean selected) {
        cartService.toggleSelected(skuId, selected);
        return R.ok();
    }

    @Operation(summary = "全选/取消全选")
    @PutMapping("/select/all")
    public R<Void> toggleAllSelected(@RequestParam("selected") Boolean selected) {
        cartService.toggleAllSelected(selected);
        return R.ok();
    }

    @Operation(summary = "购物车数量")
    @GetMapping("/count")
    public R<Integer> getCartCount() {
        return R.ok(cartService.getCartCount());
    }

    @Operation(summary = "清空购物车")
    @DeleteMapping("/clear")
    public R<Void> clearCart() {
        cartService.clearCart();
        return R.ok();
    }

    @Operation(summary = "获取选中商品（结算）")
    @GetMapping("/selected")
    public R<List<CartItem>> getSelectedItems() {
        return R.ok(cartService.getSelectedItems());
    }
}
