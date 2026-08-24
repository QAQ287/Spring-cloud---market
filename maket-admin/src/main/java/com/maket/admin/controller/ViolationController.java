package com.maket.admin.controller;

import com.maket.admin.entity.UserViolation;
import com.maket.admin.service.ViolationService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "违规处罚管理")
@RestController
@RequestMapping("/admin/violation")
@RequiredArgsConstructor
public class ViolationController {

    private final ViolationService violationService;

    // ==================== 商家违规 ====================

    @Operation(summary = "商家违规列表")
    @GetMapping("/store/list")
    public R<PageResult<Map<String, Object>>> getStoreViolationList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return R.ok(violationService.getStoreViolationList(page, size, keyword));
    }

    @Operation(summary = "创建商家违规记录")
    @PostMapping("/store")
    public R<Void> createStoreViolation(@RequestBody Map<String, Object> params) {
        violationService.createStoreViolation(params);
        return R.ok();
    }

    @Operation(summary = "处理商家违规")
    @PostMapping("/store/handle/{id}")
    public R<Void> handleStoreViolation(
            @PathVariable("id") Long id,
            @RequestParam("penalty") String penalty,
            @RequestParam("handler") String handler,
            @RequestParam(value = "duration", required = false) Integer duration) {
        violationService.handleStoreViolation(id, penalty, handler, duration);
        return R.ok();
    }

    @Operation(summary = "撤销商家违规")
    @PostMapping("/store/revoke/{id}")
    public R<Void> revokeStoreViolation(
            @PathVariable("id") Long id,
            @RequestParam("handler") String handler) {
        violationService.revokeStoreViolation(id, handler);
        return R.ok();
    }

    // ==================== 用户违规 ====================

    @Operation(summary = "用户违规列表")
    @GetMapping("/user/list")
    public R<PageResult<UserViolation>> getUserViolationList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return R.ok(violationService.getUserViolationList(page, size, keyword));
    }

    @Operation(summary = "创建用户违规记录")
    @PostMapping("/user")
    public R<Void> createUserViolation(@RequestBody UserViolation violation) {
        violationService.createUserViolation(violation);
        return R.ok();
    }

    @Operation(summary = "处理用户违规")
    @PostMapping("/user/handle/{id}")
    public R<Void> handleUserViolation(
            @PathVariable("id") Long id,
            @RequestParam("penaltyAction") Integer penaltyAction,
            @RequestParam("penalty") String penalty,
            @RequestParam("handler") String handler,
            @RequestParam(value = "duration", required = false) Integer duration) {
        violationService.handleUserViolation(id, penaltyAction, penalty, handler, duration);
        return R.ok();
    }

    @Operation(summary = "撤销用户违规")
    @PostMapping("/user/revoke/{id}")
    public R<Void> revokeUserViolation(
            @PathVariable("id") Long id,
            @RequestParam("handler") String handler) {
        violationService.revokeUserViolation(id, handler);
        return R.ok();
    }
}
