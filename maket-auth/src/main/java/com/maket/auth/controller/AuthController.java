package com.maket.auth.controller;

import com.maket.auth.dto.LoginDTO;
import com.maket.auth.dto.RegisterDTO;
import com.maket.auth.dto.ResetPasswordDTO;
import com.maket.auth.service.AuthService;
import com.maket.auth.vo.LoginVO;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证控制器
 */
@Tag(name = "认证管理")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "账号密码登录")
    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(authService.login(dto));
    }

    @Operation(summary = "手机号验证码登录")
    @PostMapping("/login/sms")
    public R<LoginVO> loginBySms(@RequestParam(value = "phone") String phone, @RequestParam(value = "smsCode") String smsCode) {
        return R.ok(authService.loginBySms(phone, smsCode));
    }

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public R<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return R.ok();
    }

    @Operation(summary = "获取图形验证码")
    @GetMapping("/captcha")
    public R<Map<String, String>> getCaptcha() {
        return R.ok(authService.generateCaptcha());
    }

    @Operation(summary = "发送短信验证码")
    @PostMapping("/sms/send")
    public R<Void> sendSmsCode(@RequestParam(value = "phone") String phone) {
        authService.sendSmsCode(phone);
        return R.ok();
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public R<Void> logout() {
        authService.logout();
        return R.ok();
    }

    @Operation(summary = "退出所有设备")
    @PostMapping("/logout/all")
    public R<Void> logoutAll() {
        authService.logoutAll();
        return R.ok();
    }

    @Operation(summary = "注销账号")
    @PostMapping("/account/cancel")
    public R<Void> cancelAccount() {
        authService.cancelAccount();
        return R.ok();
    }

    @Operation(summary = "重置密码")
    @PostMapping("/password/reset")
    public R<Void> resetPassword(@Valid @RequestBody ResetPasswordDTO dto) {
        authService.resetPassword(dto);
        return R.ok();
    }

    // ==================== 角色管理 ====================

    @Operation(summary = "为用户追加商家角色")
    @PutMapping("/role/add-merchant/{userId}")
    public R<Void> addMerchantRole(@PathVariable Long userId) {
        authService.addMerchantRole(userId);
        return R.ok();
    }

    // ==================== 统计接口（运营后台调用） ====================

    @Operation(summary = "总用户数")
    @GetMapping("/stats/total")
    public R<Long> getTotalUsers() {
        return R.ok(authService.getTotalUsers());
    }

    @Operation(summary = "今日新增用户")
    @GetMapping("/stats/today")
    public R<Long> getTodayNewUsers() {
        return R.ok(authService.getTodayNewUsers());
    }

    @Operation(summary = "性别分布")
    @GetMapping("/stats/gender-distribution")
    public R<java.util.List<java.util.Map<String, Object>>> getGenderDistribution() {
        return R.ok(authService.getGenderDistribution());
    }

    @Operation(summary = "等级分布")
    @GetMapping("/stats/level-distribution")
    public R<java.util.List<java.util.Map<String, Object>>> getLevelDistribution() {
        return R.ok(authService.getLevelDistribution());
    }

    @Operation(summary = "近N天每日新增用户趋势（供运营大盘使用）")
    @GetMapping("/stats/daily-trend")
    public R<java.util.Map<String, Object>> getDailyNewUserTrend(
            @RequestParam(value = "days", defaultValue = "7") Integer days) {
        return R.ok(authService.getDailyNewUserTrend(days));
    }

    @Operation(summary = "用户列表（供画像同步）")
    @GetMapping("/user/list-all")
    public R<java.util.List<java.util.Map<String, Object>>> getUserList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "500") int size) {
        return R.ok(authService.getUserList(page, size));
    }

    // ==================== 商家子账号管理（被 maket-store 通过 Feign 调用） ====================

    @Operation(summary = "创建商家子账号用户（由店主直接创建，状态正常）")
    @PostMapping("/merchant-staff/create")
    public R<Long> createMerchantStaff(@RequestBody java.util.Map<String, Object> params) {
        return R.ok(authService.createMerchantStaff(params));
    }

    @Operation(summary = "更新商家子账号用户信息（昵称/密码）")
    @PutMapping("/merchant-staff/update/{userId}")
    public R<Void> updateMerchantStaff(@PathVariable Long userId,
                                       @RequestBody java.util.Map<String, Object> params) {
        authService.updateMerchantStaff(userId, params);
        return R.ok();
    }

    @Operation(summary = "批量查询用户基础信息（供子账号列表拼装）")
    @PostMapping("/user/batch-info")
    public R<java.util.Map<Long, java.util.Map<String, Object>>> batchGetUserInfo(
            @RequestBody java.util.List<Long> userIds) {
        return R.ok(authService.batchGetUserInfo(userIds));
    }

    // ==================== 员工管理（运营后台内部操作） ====================

    @Operation(summary = "创建员工账号")
    @PostMapping("/staff/create")
    public R<java.util.Map<String, Object>> createStaff(@RequestBody java.util.Map<String, Object> params) {
        return R.ok(authService.createStaff(params));
    }

    @Operation(summary = "员工列表")
    @GetMapping("/staff/list")
    public R<com.maket.common.result.PageResult<java.util.Map<String, Object>>> getStaffList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return R.ok(authService.getStaffList(page, size, keyword));
    }

    @Operation(summary = "激活员工账号")
    @PostMapping("/staff/activate")
    public R<Void> activateStaff(@RequestBody java.util.Map<String, Object> params) {
        authService.activateStaff(
                (String) params.get("token"),
                (String) params.get("phone"),
                (String) params.get("password"));
        return R.ok();
    }

    @Operation(summary = "禁用/启用员工")
    @PutMapping("/staff/status/{userId}")
    public R<Void> updateStaffStatus(@PathVariable("userId") Long userId, @RequestParam("status") Integer status) {
        authService.updateStaffStatus(userId, status);
        return R.ok();
    }

    @Operation(summary = "重置员工激活Token")
    @PutMapping("/staff/reset-activation/{userId}")
    public R<java.util.Map<String, Object>> resetActivation(@PathVariable Long userId) {
        return R.ok(authService.resetActivation(userId));
    }
}
