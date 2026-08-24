package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.admin.entity.SysChannel;
import com.maket.admin.mapper.SysChannelMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 渠道管理服务 - 支持平台渠道、推广渠道、支付渠道分组管理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelService {

    private final SysChannelMapper channelMapper;

    public List<SysChannel> getChannelList() {
        return channelMapper.selectList(new LambdaQueryWrapper<SysChannel>()
                .orderByAsc(SysChannel::getChannelGroup, SysChannel::getChannelCode));
    }

    /**
     * 按分组获取渠道列表
     */
    public List<SysChannel> getChannelListByGroup(String channelGroup) {
        LambdaQueryWrapper<SysChannel> wrapper = new LambdaQueryWrapper<SysChannel>();
        if (channelGroup != null && !channelGroup.isEmpty()) {
            wrapper.eq(SysChannel::getChannelGroup, channelGroup);
        }
        wrapper.orderByAsc(SysChannel::getChannelCode);
        return channelMapper.selectList(wrapper);
    }

    public SysChannel getChannelById(Long id) {
        return channelMapper.selectById(id);
    }

    public void createChannel(SysChannel channel) {
        if (channel.getChannelGroup() == null) channel.setChannelGroup("platform");
        channelMapper.insert(channel);
    }

    public void updateChannel(SysChannel channel) {
        channelMapper.updateById(channel);
    }

    public void deleteChannel(Long id) {
        channelMapper.deleteById(id);
    }

    public void updateChannelStatus(Long id, Integer status) {
        SysChannel channel = channelMapper.selectById(id);
        if (channel != null) {
            channel.setStatus(status);
            channelMapper.updateById(channel);
        }
    }
}
