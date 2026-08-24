package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.admin.entity.SysPopup;
import com.maket.admin.mapper.SysPopupMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 弹窗管理服务 - 支持频次控制、定向人群、高并发投放
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PopupService {

    private final SysPopupMapper popupMapper;

    public List<SysPopup> getPopupList() {
        return popupMapper.selectList(new LambdaQueryWrapper<SysPopup>()
                .orderByAsc(SysPopup::getSort));
    }

    public SysPopup getPopupById(Long id) {
        return popupMapper.selectById(id);
    }

    /**
     * 获取当前应展示的弹窗列表（C端调用）
     * 根据时间范围、状态筛选有效的弹窗
     */
    public List<SysPopup> getActivePopups(String position) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<SysPopup> wrapper = new LambdaQueryWrapper<SysPopup>()
                .eq(SysPopup::getStatus, 1)
                .le(SysPopup::getStartTime, now)
                .ge(SysPopup::getEndTime, now);
        if (position != null && !position.isEmpty()) {
            wrapper.eq(SysPopup::getPosition, position);
        }
        wrapper.orderByAsc(SysPopup::getSort);
        List<SysPopup> all = popupMapper.selectList(wrapper);
        // 仅返回当前时间窗口内有效的弹窗
        return all.stream()
                .filter(p -> p.getStartTime() == null || !p.getStartTime().isAfter(now))
                .filter(p -> p.getEndTime() == null || !p.getEndTime().isBefore(now))
                .collect(Collectors.toList());
    }

    public void createPopup(SysPopup popup) {
        if (popup.getFrequency() == null) popup.setFrequency("always");
        if (popup.getCloseable() == null) popup.setCloseable(1);
        popupMapper.insert(popup);
    }

    public void updatePopup(SysPopup popup) {
        popupMapper.updateById(popup);
    }

    public void deletePopup(Long id) {
        popupMapper.deleteById(id);
    }

    public void updatePopupStatus(Long id, Integer status) {
        SysPopup popup = popupMapper.selectById(id);
        if (popup != null) {
            popup.setStatus(status);
            popupMapper.updateById(popup);
        }
    }
}
