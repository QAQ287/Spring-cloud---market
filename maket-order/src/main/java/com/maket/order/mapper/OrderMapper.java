package com.maket.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("SELECT COUNT(*) FROM t_order WHERE user_id = #{userId} AND status = #{status} AND deleted = 0")
    long countByStatus(@Param("userId") Long userId, @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM t_order WHERE deleted = 0")
    long countTotalOrders();

    @Select("SELECT COUNT(*) FROM t_order WHERE DATE(create_time) = CURDATE() AND deleted = 0")
    long countTodayOrders();

    @Select("SELECT COALESCE(SUM(pay_amount), 0) FROM t_order WHERE status >= 1 AND deleted = 0")
    java.math.BigDecimal sumTotalRevenue();

    @Select("SELECT COALESCE(SUM(pay_amount), 0) FROM t_order WHERE DATE(create_time) = CURDATE() AND status >= 1 AND deleted = 0")
    java.math.BigDecimal sumTodayRevenue();

    /**
     * 按店铺+时间区间统计订单总金额（已支付订单，status>=1）
     */
    @Select("SELECT COALESCE(SUM(pay_amount), 0) FROM t_order " +
            "WHERE store_id = #{storeId} AND status >= 1 AND deleted = 0 " +
            "AND create_time >= #{startTime} AND create_time <= #{endTime}")
    BigDecimal sumOrderAmountByStoreAndDate(@Param("storeId") Long storeId,
                                            @Param("startTime") LocalDateTime startTime,
                                            @Param("endTime") LocalDateTime endTime);

    /**
     * 按店铺+时间区间统计订单数（已支付订单，status>=1）
     */
    @Select("SELECT COUNT(*) FROM t_order " +
            "WHERE store_id = #{storeId} AND status >= 1 AND deleted = 0 " +
            "AND create_time >= #{startTime} AND create_time <= #{endTime}")
    long countOrdersByStoreAndDate(@Param("storeId") Long storeId,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime);

    /**
     * 按店铺+时间区间统计退款总金额（status=5 售后中的订单）
     */
    @Select("SELECT COALESCE(SUM(pay_amount), 0) FROM t_order " +
            "WHERE store_id = #{storeId} AND status = 5 AND deleted = 0 " +
            "AND create_time >= #{startTime} AND create_time <= #{endTime}")
    BigDecimal sumRefundAmountByStoreAndDate(@Param("storeId") Long storeId,
                                             @Param("startTime") LocalDateTime startTime,
                                             @Param("endTime") LocalDateTime endTime);

    /**
     * 统计今日下单的独立用户数（作为今日访客数的下界，用于转化率计算）
     */
    @Select("SELECT COUNT(DISTINCT user_id) FROM t_order " +
            "WHERE DATE(create_time) = CURDATE() AND deleted = 0")
    long countTodayDistinctUsers();

    /**
     * 按店铺统计今日下单的独立用户数
     */
    @Select("SELECT COUNT(DISTINCT user_id) FROM t_order " +
            "WHERE store_id = #{storeId} AND DATE(create_time) = CURDATE() AND deleted = 0")
    long countTodayDistinctUsersByStore(@Param("storeId") Long storeId);

    /**
     * 按店铺统计今日营收（已支付订单，status>=1）
     */
    @Select("SELECT COALESCE(SUM(pay_amount), 0) FROM t_order " +
            "WHERE store_id = #{storeId} AND status >= 1 AND DATE(create_time) = CURDATE() AND deleted = 0")
    java.math.BigDecimal sumTodayRevenueByStore(@Param("storeId") Long storeId);

    /**
     * 按店铺+日期区间统计每日销量与营收（已支付订单 status>=1）
     * 返回每行：date, orderCount, revenue
     */
    @Select("SELECT DATE(create_time) AS date, COUNT(*) AS orderCount, COALESCE(SUM(pay_amount),0) AS revenue " +
            "FROM t_order " +
            "WHERE store_id = #{storeId} AND status >= 1 AND deleted = 0 " +
            "AND create_time >= #{startTime} AND create_time <= #{endTime} " +
            "GROUP BY DATE(create_time) ORDER BY date")
    List<java.util.Map<String, Object>> dailySalesByStore(@Param("storeId") Long storeId,
                                                           @Param("startTime") LocalDateTime startTime,
                                                           @Param("endTime") LocalDateTime endTime);

    /**
     * 按店铺统计各订单状态数量分布
     * 返回每行：status, count
     */
    @Select("SELECT status, COUNT(*) AS count FROM t_order " +
            "WHERE store_id = #{storeId} AND deleted = 0 GROUP BY status")
    List<java.util.Map<String, Object>> orderStatusDistByStore(@Param("storeId") Long storeId);

    /**
     * 按店铺统计总订单数（含全部状态）
     */
    @Select("SELECT COUNT(*) FROM t_order WHERE store_id = #{storeId} AND deleted = 0")
    long countTotalOrdersByStore(@Param("storeId") Long storeId);

    /**
     * 按店铺统计总营收（已支付订单 status>=1）
     */
    @Select("SELECT COALESCE(SUM(pay_amount), 0) FROM t_order " +
            "WHERE store_id = #{storeId} AND status >= 1 AND deleted = 0")
    java.math.BigDecimal sumTotalRevenueByStore(@Param("storeId") Long storeId);

    /**
     * 全平台按日订单与营收趋势（已支付订单 status>=1）
     * 返回每行：date, orderCount, revenue
     */
    @Select("SELECT DATE(create_time) AS date, COUNT(*) AS orderCount, COALESCE(SUM(pay_amount),0) AS revenue " +
            "FROM t_order " +
            "WHERE status >= 1 AND deleted = 0 " +
            "AND create_time >= #{startTime} AND create_time <= #{endTime} " +
            "GROUP BY DATE(create_time) ORDER BY date")
    List<java.util.Map<String, Object>> dailySales(@Param("startTime") LocalDateTime startTime,
                                                    @Param("endTime") LocalDateTime endTime);

    /**
     * 全平台支付方式分布（已支付订单 status>=1）
     * 返回每行：payType, count, amount
     */
    @Select("SELECT pay_type AS payType, COUNT(*) AS count, COALESCE(SUM(pay_amount),0) AS amount " +
            "FROM t_order WHERE status >= 1 AND deleted = 0 GROUP BY pay_type")
    List<java.util.Map<String, Object>> payTypeDistribution();

    /**
     * 按店铺+日期区间汇总订单统计（已支付订单 status>=1）
     * 返回：orderCount, totalAmount, refundAmount
     */
    @Select("SELECT " +
            "  COUNT(*) AS orderCount, " +
            "  COALESCE(SUM(CASE WHEN status >= 1 THEN pay_amount ELSE 0 END), 0) AS totalAmount, " +
            "  COALESCE(SUM(CASE WHEN status = 4 AND cancel_reason LIKE '售后退款%' THEN pay_amount ELSE 0 END), 0) AS refundAmount " +
            "FROM t_order " +
            "WHERE store_id = #{storeId} AND deleted = 0 " +
            "AND create_time >= STR_TO_DATE(#{startDate}, '%Y-%m-%d') " +
            "AND create_time < DATE_ADD(STR_TO_DATE(#{endDate}, '%Y-%m-%d'), INTERVAL 1 DAY)")
    java.util.Map<String, Object> sumByStoreAndDate(@Param("storeId") Long storeId,
                                                     @Param("startDate") String startDate,
                                                     @Param("endDate") String endDate);
}
