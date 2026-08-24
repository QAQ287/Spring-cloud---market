package com.maket.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.marketing.entity.ActivitySchedule;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ActivityScheduleMapper extends BaseMapper<ActivitySchedule> {

    default List<ActivitySchedule> selectActive(LocalDateTime now) {
        return selectList(new LambdaQueryWrapper<ActivitySchedule>()
                .eq(ActivitySchedule::getStatus, 2)
                .le(ActivitySchedule::getStartTime, now)
                .ge(ActivitySchedule::getEndTime, now)
                .orderByAsc(ActivitySchedule::getPriority));
    }

    default List<ActivitySchedule> selectUpcoming(LocalDateTime now) {
        return selectList(new LambdaQueryWrapper<ActivitySchedule>()
                .eq(ActivitySchedule::getStatus, 1)
                .gt(ActivitySchedule::getStartTime, now)
                .orderByAsc(ActivitySchedule::getStartTime));
    }

    default List<ActivitySchedule> selectByType(String activityType) {
        return selectList(new LambdaQueryWrapper<ActivitySchedule>()
                .eq(ActivitySchedule::getActivityType, activityType)
                .orderByDesc(ActivitySchedule::getCreateTime));
    }
}