package com.maket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.order.entity.LogisticsInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LogisticsInfoMapper extends BaseMapper<LogisticsInfo> {

    @Select("SELECT * FROM t_logistics_info WHERE order_sn = #{orderSn}")
    LogisticsInfo selectByOrderSn(String orderSn);

    @Select("SELECT * FROM t_logistics_info WHERE logistics_no = #{logisticsNo}")
    LogisticsInfo selectByLogisticsNo(String logisticsNo);
}