package com.maket.admin.controller;

import com.maket.admin.entity.SysChannel;
import com.maket.admin.service.ChannelService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "渠道管理")
@RestController
@RequestMapping("/admin/channel")
@RequiredArgsConstructor
public class ChannelController {

    private final ChannelService channelService;

    @Operation(summary = "渠道列表")
    @GetMapping("/list")
    public R<List<SysChannel>> getChannelList(
            @RequestParam(value = "channelGroup", required = false) String channelGroup) {
        if (channelGroup != null && !channelGroup.isEmpty()) {
            return R.ok(channelService.getChannelListByGroup(channelGroup));
        }
        return R.ok(channelService.getChannelList());
    }

    @Operation(summary = "渠道详情")
    @GetMapping("/{id}")
    public R<SysChannel> getChannelById(@PathVariable Long id) {
        return R.ok(channelService.getChannelById(id));
    }

    @Operation(summary = "创建渠道")
    @PostMapping
    public R<Void> createChannel(@RequestBody SysChannel channel) {
        channelService.createChannel(channel);
        return R.ok();
    }

    @Operation(summary = "更新渠道")
    @PutMapping
    public R<Void> updateChannel(@RequestBody SysChannel channel) {
        channelService.updateChannel(channel);
        return R.ok();
    }

    @Operation(summary = "删除渠道")
    @DeleteMapping("/{id}")
    public R<Void> deleteChannel(@PathVariable Long id) {
        channelService.deleteChannel(id);
        return R.ok();
    }

    @Operation(summary = "更新渠道状态")
    @PutMapping("/{id}/status")
    public R<Void> updateChannelStatus(@PathVariable Long id, @RequestParam Integer status) {
        channelService.updateChannelStatus(id, status);
        return R.ok();
    }
}
