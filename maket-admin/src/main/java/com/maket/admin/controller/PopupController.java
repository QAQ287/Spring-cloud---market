package com.maket.admin.controller;

import com.maket.admin.entity.SysPopup;
import com.maket.admin.service.PopupService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "弹窗管理")
@RestController
@RequestMapping("/admin/popup")
@RequiredArgsConstructor
public class PopupController {

    private final PopupService popupService;

    @Operation(summary = "弹窗列表")
    @GetMapping("/list")
    public R<List<SysPopup>> getPopupList() {
        return R.ok(popupService.getPopupList());
    }

    @Operation(summary = "获取当前有效弹窗（C端使用）")
    @GetMapping("/active")
    public R<List<SysPopup>> getActivePopups(@RequestParam(value = "position", required = false) String position) {
        return R.ok(popupService.getActivePopups(position));
    }

    @Operation(summary = "弹窗详情")
    @GetMapping("/{id}")
    public R<SysPopup> getPopupById(@PathVariable Long id) {
        return R.ok(popupService.getPopupById(id));
    }

    @Operation(summary = "创建弹窗")
    @PostMapping
    public R<Void> createPopup(@RequestBody SysPopup popup) {
        popupService.createPopup(popup);
        return R.ok();
    }

    @Operation(summary = "更新弹窗")
    @PutMapping
    public R<Void> updatePopup(@RequestBody SysPopup popup) {
        popupService.updatePopup(popup);
        return R.ok();
    }

    @Operation(summary = "删除弹窗")
    @DeleteMapping("/{id}")
    public R<Void> deletePopup(@PathVariable Long id) {
        popupService.deletePopup(id);
        return R.ok();
    }

    @Operation(summary = "更新弹窗状态")
    @PutMapping("/{id}/status")
    public R<Void> updatePopupStatus(@PathVariable Long id, @RequestParam Integer status) {
        popupService.updatePopupStatus(id, status);
        return R.ok();
    }
}
