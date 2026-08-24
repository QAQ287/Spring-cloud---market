package com.maket.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.admin.entity.MarketingEffect;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MarketingEffectMapper extends BaseMapper<MarketingEffect> {

    @Select("SELECT activity_type, SUM(exposure_count) as exposureCount, SUM(click_count) as clickCount, SUM(order_count) as orderCount, SUM(order_amount) as orderAmount, SUM(revenue) as revenue FROM t_marketing_effect WHERE start_time >= #{startTime} AND end_time <= #{endTime} GROUP BY activity_type")
    List<MarketingEffect> getEffectByType(LocalDateTime startTime, LocalDateTime endTime);

    @Select("SELECT * FROM t_marketing_effect WHERE start_time >= #{startTime} ORDER BY roi DESC LIMIT 10")
    List<MarketingEffect> getTopROI(LocalDateTime startTime);
}