package com.maket.admin.controller;

import com.maket.admin.service.UserManageService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Tag(name = "用户管理")
@RestController
@RequestMapping("/admin/user")
@RequiredArgsConstructor
public class UserManageController {

    private final UserManageService userManageService;

    @Operation(summary = "用户列表")
    @GetMapping("/list")
    public R<PageResult<Map<String, Object>>> getUserList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return R.ok(userManageService.getUserList(page, size, keyword));
    }

    @Operation(summary = "创建用户")
    @PostMapping
    public R<Void> createUser(@RequestBody Map<String, Object> user) {
        userManageService.createUser(user);
        return R.ok();
    }

    @Operation(summary = "更新用户")
    @PutMapping("/{id}")
    public R<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> user) {
        userManageService.updateUser(id, user);
        return R.ok();
    }

    @Operation(summary = "更新用户状态")
    @PutMapping("/status/{id}")
    public R<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        userManageService.updateUserStatus(id, status);
        return R.ok();
    }

    @Operation(summary = "应用用户处罚")
    @PutMapping("/penalty/{id}")
    public R<Void> applyPenalty(@PathVariable Long id,
                                @RequestParam(required = false) Integer commentBanned,
                                @RequestParam(required = false) Integer orderBanned,
                                @RequestParam(required = false) BigDecimal purchaseLimit) {
        userManageService.applyPenalty(id, commentBanned, orderBanned, purchaseLimit);
        return R.ok();
    }
}
