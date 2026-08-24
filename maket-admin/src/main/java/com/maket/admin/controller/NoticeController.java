package com.maket.admin.controller;

import com.maket.admin.entity.SysNotice;
import com.maket.admin.service.NoticeService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "公告管理")
@RestController
@RequestMapping("/admin/notice")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "公告列表")
    @GetMapping("/list")
    public R<PageResult<SysNotice>> getNoticeList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "status", required = false) Integer status) {
        return R.ok(noticeService.getNoticeList(page, size, keyword, type, status));
    }

    @Operation(summary = "公告详情")
    @GetMapping("/{id}")
    public R<SysNotice> getNoticeById(@PathVariable Long id) {
        return R.ok(noticeService.getNoticeById(id));
    }

    @Operation(summary = "创建公告")
    @PostMapping
    public R<Void> createNotice(@RequestBody SysNotice notice) {
        noticeService.createNotice(notice);
        return R.ok();
    }

    @Operation(summary = "更新公告")
    @PutMapping
    public R<Void> updateNotice(@RequestBody SysNotice notice) {
        noticeService.updateNotice(notice);
        return R.ok();
    }

    @Operation(summary = "删除公告")
    @DeleteMapping("/{id}")
    public R<Void> deleteNotice(@PathVariable Long id) {
        noticeService.deleteNotice(id);
        return R.ok();
    }

    @Operation(summary = "发布公告")
    @PutMapping("/{id}/publish")
    public R<Void> publishNotice(@PathVariable Long id) {
        noticeService.publishNotice(id);
        return R.ok();
    }

    @Operation(summary = "下架公告")
    @PutMapping("/{id}/unpublish")
    public R<Void> unpublishNotice(@PathVariable Long id) {
        noticeService.unpublishNotice(id);
        return R.ok();
    }

    @Operation(summary = "获取已发布公告（C端使用）")
    @GetMapping("/active")
    public R<List<SysNotice>> getActiveNotices(@RequestParam(value = "position", required = false) String position) {
        return R.ok(noticeService.getActiveNotices(position));
    }
}
