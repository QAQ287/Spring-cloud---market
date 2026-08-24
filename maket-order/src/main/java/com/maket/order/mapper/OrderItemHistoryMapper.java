package com.maket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.order.entity.OrderItemHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单明细历史归档表 Mapper
 */
@Mapper
public interface OrderItemHistoryMapper extends BaseMapper<OrderItemHistory> {
}
