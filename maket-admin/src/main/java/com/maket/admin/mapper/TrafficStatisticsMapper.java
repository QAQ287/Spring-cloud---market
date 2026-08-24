package com.maket.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.admin.entity.TrafficStatistics;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface TrafficStatisticsMapper extends BaseMapper<TrafficStatistics> {

    @Select("SELECT date, SUM(pv) as pv, SUM(uv) as uv, SUM(ip) as ip, SUM(new_user_count) as newUserCount, SUM(bounce_count) as bounceCount FROM t_traffic_statistics WHERE date >= #{startDate} AND date <= #{endDate} AND channel = 'all' GROUP BY date ORDER BY date")
    List<TrafficStatistics> getDailyStats(LocalDate startDate, LocalDate endDate);

    @Select("SELECT channel, SUM(pv) as pv, SUM(uv) as uv FROM t_traffic_statistics WHERE date >= #{startDate} AND date <= #{endDate} GROUP BY channel ORDER BY pv DESC")
    List<TrafficStatistics> getChannelStats(LocalDate startDate, LocalDate endDate);

    @Select("SELECT device, SUM(pv) as pv, SUM(uv) as uv FROM t_traffic_statistics WHERE date >= #{startDate} AND date <= #{endDate} AND channel = 'all' GROUP BY device")
    List<TrafficStatistics> getDeviceStats(LocalDate startDate, LocalDate endDate);
}