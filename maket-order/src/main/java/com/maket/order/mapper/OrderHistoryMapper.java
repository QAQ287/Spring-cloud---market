package com.maket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.order.entity.OrderHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单历史归档表 Mapper
 *
 * 注意：归档表只读，不提供 update/delete 接口（数据迁移由 OrderArchiveService 通过批量 insert/delete 完成）
 */
@Mapper
public interface OrderHistoryMapper extends BaseMapper<OrderHistory> {
}
