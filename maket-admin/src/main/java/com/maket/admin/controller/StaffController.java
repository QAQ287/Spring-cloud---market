package com.maket.admin.controller;

import com.maket.admin.feign.StaffFeign;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 员工管理控制器（运营后台内部操作，无公开注册入口）
 */
@Tag(name = "员工管理")
@RestController
@RequestMapping("/admin/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffFeign staffFeign;

    @Operation(summary = "创建员工")
    @PostMapping("/create")
    public R<Map<String, Object>> createStaff(@RequestBody Map<String, Object> params) {
        return staffFeign.createStaff(params);
    }

    @Operation(summary = "员工列表")
    @GetMapping("/list")
    public R<PageResult<Map<String, Object>>> getStaffList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return staffFeign.getStaffList(page, size, keyword);
    }

    @Operation(summary = "禁用/启用员工")
    @PutMapping("/status/{userId}")
    public R<Void> updateStaffStatus(@PathVariable("userId") Long userId, @RequestParam("status") Integer status) {
        return staffFeign.updateStaffStatus(userId, status);
    }

    @Operation(summary = "重置激活链接")
    @PutMapping("/reset-activation/{userId}")
    public R<Map<String, Object>> resetActivation(@PathVariable Long userId) {
        return staffFeign.resetActivation(userId);
    }
}
