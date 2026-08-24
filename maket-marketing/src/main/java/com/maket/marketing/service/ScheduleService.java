package com.maket.marketing.service;

import com.maket.marketing.entity.ActivitySchedule;
import com.maket.marketing.mapper.ActivityScheduleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 活动排期服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ActivityScheduleMapper scheduleMapper;

    /**
     * 创建排期
     */
    @Transactional
    public void createSchedule(ActivitySchedule schedule) {
        schedule.setStatus(0); // 草稿
        schedule.setCreateTime(LocalDateTime.now());
        schedule.setUpdateTime(LocalDateTime.now());
        scheduleMapper.insert(schedule);
        log.info("创建活动排期: {}", schedule.getActivityName());
    }

    /**
     * 更新排期
     */
    @Transactional
    public void updateSchedule(ActivitySchedule schedule) {
        schedule.setUpdateTime(LocalDateTime.now());
        scheduleMapper.updateById(schedule);
        log.info("更新活动排期: {}", schedule.getActivityName());
    }

    /**
     * 发布排期
     */
    @Transactional
    public void publishSchedule(Long id) {
        ActivitySchedule schedule = scheduleMapper.selectById(id);
        if (schedule != null && schedule.getStatus() == 0) {
            schedule.setStatus(1); // 待发布
            schedule.setUpdateTime(LocalDateTime.now());
            scheduleMapper.updateById(schedule);
            log.info("发布活动排期: {}", schedule.getActivityName());
        }
    }

    /**
     * 取消排期
     */
    @Transactional
    public void cancelSchedule(Long id) {
        ActivitySchedule schedule = scheduleMapper.selectById(id);
        if (schedule != null) {
            schedule.setStatus(4); // 已取消
            schedule.setUpdateTime(LocalDateTime.now());
            scheduleMapper.updateById(schedule);
            log.info("取消活动排期: {}", schedule.getActivityName());
        }
    }

    /**
     * 获取进行中的活动
     */
    public List<ActivitySchedule> getActiveSchedules() {
        return scheduleMapper.selectActive(LocalDateTime.now());
    }

    /**
     * 获取即将开始的活动
     */
    public List<ActivitySchedule> getUpcomingSchedules() {
        return scheduleMapper.selectUpcoming(LocalDateTime.now());
    }

    /**
     * 获取活动详情
     */
    public ActivitySchedule getScheduleById(Long id) {
        return scheduleMapper.selectById(id);
    }

    /**
     * 定时任务：检查并启动活动
     */
    @Scheduled(fixedRate = 60000) // 每分钟检查一次
    public void checkAndStartActivities() {
        LocalDateTime now = LocalDateTime.now();
        List<ActivitySchedule> schedules = scheduleMapper.selectUpcoming(now);
        
        for (ActivitySchedule schedule : schedules) {
            if (schedule.getStartTime().isBefore(now) || schedule.getStartTime().isEqual(now)) {
                schedule.setStatus(2); // 进行中
                schedule.setUpdateTime(now);
                scheduleMapper.updateById(schedule);
                log.info("活动开始: {}", schedule.getActivityName());
                // 触发活动开始逻辑（如预热缓存等）
                triggerActivityStart(schedule);
            }
        }
    }

    /**
     * 定时任务：检查并结束活动
     */
    @Scheduled(fixedRate = 60000) // 每分钟检查一次
    public void checkAndEndActivities() {
        LocalDateTime now = LocalDateTime.now();
        List<ActivitySchedule> activeSchedules = scheduleMapper.selectActive(now);
        
        for (ActivitySchedule schedule : activeSchedules) {
            if (schedule.getEndTime().isBefore(now)) {
                schedule.setStatus(3); // 已结束
                schedule.setUpdateTime(now);
                scheduleMapper.updateById(schedule);
                log.info("活动结束: {}", schedule.getActivityName());
                // 触发活动结束逻辑
                triggerActivityEnd(schedule);
            }
        }
    }

    /**
     * 触发活动开始
     */
    private void triggerActivityStart(ActivitySchedule schedule) {
        // 可以在这里添加预热缓存、发送通知等逻辑
        log.debug("触发活动开始: {}", schedule.getActivityCode());
    }

    /**
     * 触发活动结束
     */
    private void triggerActivityEnd(ActivitySchedule schedule) {
        // 可以在这里添加清理缓存、统计数据等逻辑
        log.debug("触发活动结束: {}", schedule.getActivityCode());
    }
}