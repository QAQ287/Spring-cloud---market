package com.maket.message.controller;

import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.message.entity.Message;
import com.maket.message.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "消息管理")
@RestController
@RequestMapping("/message")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @Operation(summary = "消息列表")
    @GetMapping("/list")
    public R<PageResult<Message>> getMessageList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "type", required = false) Integer type) {
        return R.ok(messageService.getMessageList(page, size, type));
    }

    @Operation(summary = "标记已读")
    @PutMapping("/read/{id}")
    public R<Void> markAsRead(@PathVariable("id") Long id) {
        messageService.markAsRead(id);
        return R.ok();
    }

    @Operation(summary = "全部标记已读")
    @PutMapping("/read/all")
    public R<Void> markAllAsRead() {
        messageService.markAllAsRead();
        return R.ok();
    }

    @Operation(summary = "删除消息")
    @DeleteMapping("/{id}")
    public R<Void> deleteMessage(@PathVariable("id") Long id) {
        messageService.deleteMessage(id);
        return R.ok();
    }

    @Operation(summary = "未读消息数")
    @GetMapping("/unread/count")
    public R<Long> getUnreadCount() {
        return R.ok(messageService.getUnreadCount());
    }
}
