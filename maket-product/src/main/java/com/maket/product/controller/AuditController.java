package com.maket.product.controller;

import com.maket.product.entity.ContentAudit;
import com.maket.product.service.AuditService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 审核控制器
 */
@Tag(name = "内容审核")
@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @Operation(summary = "创建审核记录")
    @PostMapping("/create")
    public R<Void> createAudit(
            @RequestParam("targetType") String targetType,
            @RequestParam("targetId") Long targetId,
            @RequestParam("content") String content,
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "submitterId", required = false) Long submitterId) {
        auditService.createAudit(targetType, targetId, content, storeId, submitterId);
        return R.ok();
    }

    @Operation(summary = "审核通过")
    @PostMapping("/pass/{id}")
    public R<Void> passAudit(@PathVariable("id") Long id, @RequestParam("auditor") String auditor) {
        auditService.passAudit(id, auditor);
        return R.ok();
    }

    @Operation(summary = "拒绝审核")
    @PostMapping("/reject/{id}")
    public R<Void> rejectAudit(
            @PathVariable("id") Long id,
            @RequestParam("auditor") String auditor,
            @RequestParam("reason") String reason) {
        auditService.rejectAudit(id, auditor, reason);
        return R.ok();
    }

    @Operation(summary = "获取待审核列表")
    @GetMapping("/pending")
    public R<PageResult<ContentAudit>> getPendingList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "targetType", required = false) String targetType) {
        return R.ok(auditService.getPendingList(page, size, targetType));
    }

    @Operation(summary = "获取审核详情")
    @GetMapping("/{id}")
    public R<ContentAudit> getAuditById(@PathVariable("id") Long id) {
        return R.ok(auditService.getAuditById(id));
    }
}