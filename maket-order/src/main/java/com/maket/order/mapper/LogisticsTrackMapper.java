package com.maket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.order.entity.LogisticsTrack;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface LogisticsTrackMapper extends BaseMapper<LogisticsTrack> {

    default List<LogisticsTrack> selectByLogisticsNo(String logisticsNo) {
        return selectList(new LambdaQueryWrapper<LogisticsTrack>()
                .eq(LogisticsTrack::getLogisticsNo, logisticsNo)
                .orderByDesc(LogisticsTrack::getTrackTime));
    }

    default List<LogisticsTrack> selectByOrderSn(String orderSn) {
        return selectList(new LambdaQueryWrapper<LogisticsTrack>()
                .eq(LogisticsTrack::getOrderSn, orderSn)
                .orderByDesc(LogisticsTrack::getTrackTime));
    }
}