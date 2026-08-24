package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.admin.entity.SysNotice;
import com.maket.admin.mapper.SysNoticeMapper;
import com.maket.common.result.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 公告管理服务 - 支持滚动通知、横幅通告、维护提醒、政策变更
 * 支持优先级排序、生效时间窗口、快速下发同步
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeService {

    private final SysNoticeMapper noticeMapper;

    public PageResult<SysNotice> getNoticeList(int page, int size, String keyword, String type, Integer status) {
        Page<SysNotice> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<SysNotice> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(SysNotice::getTitle, keyword)
                    .or().like(SysNotice::getSubtitle, keyword));
        }
        if (type != null && !type.isEmpty()) {
            wrapper.eq(SysNotice::getType, type);
        }
        if (status != null) {
            wrapper.eq(SysNotice::getStatus, status);
        }
        wrapper.orderByDesc(SysNotice::getPriority)
                .orderByDesc(SysNotice::getCreateTime);
        return PageResult.of(noticeMapper.selectPage(pageObj, wrapper));
    }

    public SysNotice getNoticeById(Long id) {
        return noticeMapper.selectById(id);
    }

    public void createNotice(SysNotice notice) {
        if (notice.getPriority() == null) notice.setPriority(0);
        if (notice.getCloseable() == null) notice.setCloseable(1);
        noticeMapper.insert(notice);
    }

    public void updateNotice(SysNotice notice) {
        noticeMapper.updateById(notice);
    }

    public void deleteNotice(Long id) {
        noticeMapper.deleteById(id);
    }

    /**
     * 发布公告 - 设置发布时间和生效时间
     */
    public void publishNotice(Long id) {
        SysNotice notice = noticeMapper.selectById(id);
        if (notice != null) {
            notice.setStatus(1);
            notice.setPublishTime(LocalDateTime.now());
            if (notice.getEffectiveTime() == null) {
                notice.setEffectiveTime(LocalDateTime.now());
            }
            noticeMapper.updateById(notice);
        }
    }

    /**
     * 下架公告
     */
    public void unpublishNotice(Long id) {
        SysNotice notice = noticeMapper.selectById(id);
        if (notice != null) {
            notice.setStatus(2);
            noticeMapper.updateById(notice);
        }
    }

    /**
     * 获取当前应展示的活跃公告（C端使用）
     * 按优先级排序，过滤时间窗口
     */
    public List<SysNotice> getActiveNotices(String position) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<SysNotice> wrapper = new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getStatus, 1)
                .and(w -> w.isNull(SysNotice::getEffectiveTime).or().le(SysNotice::getEffectiveTime, now))
                .and(w -> w.isNull(SysNotice::getExpireTime).or().ge(SysNotice::getExpireTime, now));
        if (position != null && !position.isEmpty()) {
            wrapper.eq(SysNotice::getPosition, position);
        }
        wrapper.orderByDesc(SysNotice::getPriority)
                .orderByDesc(SysNotice::getPublishTime);
        return noticeMapper.selectList(wrapper);
    }
}
