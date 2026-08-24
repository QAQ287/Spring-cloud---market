package com.maket.order.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.constant.MqConst;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.annotation.ReadDataSource;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.PageResult;
import com.maket.common.utils.RedisUtil;
import com.maket.common.utils.UserContext;
import com.maket.order.dto.CreateOrderDTO;
import com.maket.order.entity.Order;
import com.maket.order.entity.OrderAfterSale;
import com.maket.order.entity.OrderItem;
import com.maket.order.feign.MarketingFeign;
import com.maket.order.feign.PointsFeign;
import com.maket.order.feign.ProductFeign;
import com.maket.order.mapper.OrderAfterSaleMapper;
import com.maket.order.mapper.OrderItemMapper;
import com.maket.order.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 订单服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderAfterSaleMapper afterSaleMapper;
    private final RedisUtil redisUtil;
    private final RocketMQTemplate rocketMQTemplate;
    private final ProductFeign productFeign;
    private final MarketingFeign marketingFeign;
    private final PointsFeign pointsFeign;

    private static final Snowflake SNOWFLAKE = IdUtil.getSnowflake(1, 1);
    private static final AtomicInteger SEQUENCE = new AtomicInteger(0);

    /**
     * 创建订单（核心方法，高并发优化：主表同步插入 + 明细/库存/延迟取消MQ异步处理）
     * 注意：不再使用 @Transactional 包裹，避免事务内 Feign 调用 + MQ 发送
     */
    public Order createOrder(CreateOrderDTO dto) {
        Long userId = UserContext.requireUserId();

        // 1. 生成订单号（雪花算法+时间戳+序列号，保证唯一且有序）
        String orderSn = generateOrderSn();

        // 2. 防重复提交（Redisson 幂等锁，固定租约 30min，避免重复下单）
        String idempotentKey = "order:idempotent:" + userId + ":" + dto.getIdempotentToken();
        RLock idempotentLock = redisUtil.tryGetLock(idempotentKey, 0, 30, TimeUnit.MINUTES);
        if (idempotentLock == null) {
            throw new BizException("请勿重复提交订单");
        }

        // 3. 构建订单
        Order order = new Order();
        order.setOrderSn(orderSn);
        order.setUserId(userId);
        order.setStatus(0); // 待付款
        order.setOrderType(dto.getOrderType() != null ? dto.getOrderType() : 0);
        order.setSource(dto.getSource() != null ? dto.getSource() : 0);
        order.setRemark(dto.getRemark());

        // 收货地址
        order.setReceiverName(dto.getReceiverName());
        order.setReceiverPhone(dto.getReceiverPhone());
        order.setReceiverProvince(dto.getReceiverProvince());
        order.setReceiverCity(dto.getReceiverCity());
        order.setReceiverDistrict(dto.getReceiverDistrict());
        order.setReceiverDetailAddress(dto.getReceiverDetailAddress());

        // 4. 计算金额 + 提取店铺信息（单店铺订单模型：取第一个 item 的 storeId）
        BigDecimal totalAmount = BigDecimal.ZERO;
        Long orderStoreId = null;
        String orderStoreName = null;
        for (CreateOrderDTO.OrderItemDTO itemDTO : dto.getItems()) {
            totalAmount = totalAmount.add(itemDTO.getPrice().multiply(BigDecimal.valueOf(itemDTO.getQuantity())));
            if (orderStoreId == null && itemDTO.getStoreId() != null) {
                orderStoreId = itemDTO.getStoreId();
                orderStoreName = itemDTO.getStoreName();
            }
        }
        // 关键修复：设置订单所属店铺，否则商家端按 storeId 查询订单会查不到
        order.setStoreId(orderStoreId);
        order.setStoreName(orderStoreName);
        order.setTotalAmount(totalAmount);
        order.setFreightAmount(dto.getFreightAmount() != null ? dto.getFreightAmount() : BigDecimal.ZERO);
        order.setDiscountAmount(dto.getDiscountAmount() != null ? dto.getDiscountAmount() : BigDecimal.ZERO);
        order.setCouponAmount(dto.getCouponAmount() != null ? dto.getCouponAmount() : BigDecimal.ZERO);
        order.setCouponId(dto.getCouponId());
        order.setRedPacketAmount(dto.getRedPacketAmount() != null ? dto.getRedPacketAmount() : BigDecimal.ZERO);
        order.setRedPacketId(dto.getRedPacketId());
        order.setFullReductionAmount(dto.getFullReductionAmount() != null ? dto.getFullReductionAmount() : BigDecimal.ZERO);
        // 实付金额 = 商品总额 + 运费 - 总折扣（优惠券 + 红包 + 满减）
        BigDecimal totalReduction = order.getCouponAmount()
                .add(order.getRedPacketAmount())
                .add(order.getFullReductionAmount());
        order.setPayAmount(totalAmount
                .add(order.getFreightAmount())
                .subtract(totalReduction));

        // 5. 保存订单主表（同步插入，保证立即返回订单号可查询）
        int inserted = orderMapper.insert(order);
        if (inserted <= 0) {
            throw new BizException("创建订单失败");
        }

        // 6. 异步处理订单明细 + 锁库存 + 延迟取消（MQ削峰，避免事务内 Feign 调用）
        try {
            // 序列化订单明细 + 订单号，发MQ异步处理
            com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
            java.util.Map<String, Object> payload = new java.util.HashMap<>();
            payload.put("orderSn", orderSn);
            payload.put("orderId", order.getId());
            payload.put("items", dto.getItems());
            String msg = objectMapper.writeValueAsString(payload);
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_CREATE, msg);
        } catch (Exception e) {
            log.error("发送订单创建MQ失败, orderSn={}", orderSn, e);
            // MQ失败时降级为同步处理（保证下单成功）
            fallbackSyncCreateItems(order, dto);
        }

        // 7. 缓存订单信息
        redisUtil.set(RedisKeyConst.ORDER_KEY + orderSn, order.getId().toString(), 2, TimeUnit.HOURS);

        log.info("创建订单成功, orderSn={}, userId={}", orderSn, userId);
        return order;
    }

    /**
     * MQ失败时的同步降级处理：插明细 + 锁库存 + 发延迟取消消息
     */
    private void fallbackSyncCreateItems(Order order, CreateOrderDTO dto) {
        for (CreateOrderDTO.OrderItemDTO itemDTO : dto.getItems()) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setOrderSn(order.getOrderSn());
            item.setSpuId(itemDTO.getSpuId());
            item.setSkuId(itemDTO.getSkuId());
            item.setProductName(itemDTO.getProductName());
            item.setProductImage(itemDTO.getProductImage());
            item.setSkuSpec(itemDTO.getSkuSpec());
            item.setPrice(itemDTO.getPrice());
            item.setQuantity(itemDTO.getQuantity());
            item.setTotalPrice(itemDTO.getPrice().multiply(BigDecimal.valueOf(itemDTO.getQuantity())));
            item.setStoreId(itemDTO.getStoreId());
            item.setIsRefund(0);
            orderItemMapper.insert(item);
        }
        for (CreateOrderDTO.OrderItemDTO itemDTO : dto.getItems()) {
            try {
                productFeign.lockStock(itemDTO.getSkuId(), itemDTO.getQuantity());
            } catch (Exception e) {
                log.warn("降级锁定库存失败, skuId={}, quantity={}", itemDTO.getSkuId(), itemDTO.getQuantity(), e);
            }
        }
        try {
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_TIMEOUT + ":delay", order.getOrderSn());
        } catch (Exception e) {
            log.warn("降级发送超时消息失败, orderSn={}", order.getOrderSn(), e);
        }
    }

    /**
     * 支付成功回调
     */
    @Transactional(rollbackFor = Exception.class)
    public void paySuccess(String orderSn, String paySn, Integer payType) {
        Order order = getOrderBySn(orderSn);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR);
        }
        order.setStatus(1); // 待发货
        order.setPaySn(paySn);
        order.setPayType(payType);
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);

        // 确认库存扣减 + 更新销量
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, orderSn));
        if (items != null) {
            for (OrderItem item : items) {
                try {
                    productFeign.confirmStock(item.getSkuId(), item.getQuantity());
                } catch (Exception e) {
                    log.warn("确认库存失败, skuId={}, quantity={}", item.getSkuId(), item.getQuantity(), e);
                }
            }
        }

        // 核销优惠券
        if (order.getCouponId() != null) {
            try {
                marketingFeign.useCoupon(order.getCouponId(), order.getTotalAmount(), order.getUserId());
                log.info("优惠券已核销, couponId={}, userId={}", order.getCouponId(), order.getUserId());
            } catch (Exception e) {
                log.warn("优惠券核销失败, couponId={}, userId={}", order.getCouponId(), order.getUserId(), e);
            }
        }

        // 核销红包
        if (order.getRedPacketId() != null) {
            try {
                marketingFeign.useRedPacket(order.getRedPacketId(), order.getTotalAmount(), order.getUserId());
                log.info("红包已核销, redPacketId={}, userId={}", order.getRedPacketId(), order.getUserId());
            } catch (Exception e) {
                log.warn("红包核销失败, redPacketId={}, userId={}", order.getRedPacketId(), order.getUserId(), e);
            }
        }

        // 购物奖励积分
        try {
            pointsFeign.rewardPoints(order.getUserId(), order.getId(), order.getPayAmount());
            log.info("购物积分已奖励, userId={}, orderId={}", order.getUserId(), order.getId());
        } catch (Exception e) {
            log.warn("购物积分奖励失败, userId={}, orderId={}", order.getUserId(), order.getId(), e);
        }

        // 发送支付成功消息（通知库存服务确认扣减、通知商家等）
        try {
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_PAY, orderSn);
        } catch (Exception e) {
            log.warn("发送订单支付成功消息失败, orderSn={}", orderSn, e);
        }
        log.info("订单支付成功, orderSn={}", orderSn);
    }

    /**
     * 取消订单
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(String orderSn, String reason) {
        Long userId = UserContext.requireUserId();
        Order order = getOrderBySn(orderSn);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != 0) {
            throw new BizException(ErrorCode.ORDER_CANNOT_CANCEL);
        }
        order.setStatus(4); // 已取消
        order.setCancelTime(LocalDateTime.now());
        order.setCancelReason(reason);
        orderMapper.updateById(order);

        // 释放库存
        List<OrderItem> cancelItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, orderSn));
        if (cancelItems != null) {
            for (OrderItem item : cancelItems) {
                try {
                    productFeign.unlockStock(item.getSkuId(), item.getQuantity());
                } catch (Exception e) {
                    log.warn("释放库存失败, skuId={}, quantity={}", item.getSkuId(), item.getQuantity(), e);
                }
            }
        }

        // 发送取消消息（释放库存）
        try {
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_CANCEL, orderSn);
        } catch (Exception e) {
            log.warn("发送订单取消消息失败, orderSn={}", orderSn, e);
        }
    }

    /**
     * 确认收货
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceive(String orderSn) {
        Long userId = UserContext.requireUserId();
        Order order = getOrderBySn(orderSn);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != 2) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR);
        }
        order.setStatus(3); // 已完成
        order.setReceiveTime(LocalDateTime.now());
        order.setCompleteTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    /**
     * 商家发货
     */
    @Transactional(rollbackFor = Exception.class)
    public void delivery(String orderSn, String expressCompany, String expressNo, Long storeId) {
        Order order = getOrderBySn(orderSn);
        if (order == null || !order.getStoreId().equals(storeId)) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != 1) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR);
        }
        order.setStatus(2); // 待收货
        order.setExpressCompany(expressCompany);
        order.setExpressNo(expressNo);
        order.setDeliveryTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    /**
     * 获取订单详情
     */
    @ReadDataSource
    public Order getOrderDetail(String orderSn) {
        Order order = getOrderBySn(orderSn);
        fillOrderItems(order);
        return order;
    }

    /**
     * 获取订单明细
     */
    @ReadDataSource
    public List<OrderItem> getOrderItems(String orderSn) {
        return orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, orderSn));
    }

    /**
     * 获取用户订单列表
     */
    @ReadDataSource
    public PageResult<Order> getUserOrderList(int page, int size, Integer status) {
        Long userId = UserContext.requireUserId();
        Page<Order> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getUserId, userId);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.orderByDesc(Order::getCreateTime);
        Page<Order> result = orderMapper.selectPage(pageObj, wrapper);
        // 填充订单明细
        result.getRecords().forEach(this::fillOrderItems);
        return PageResult.of(result);
    }

    private void fillOrderItems(Order order) {
        if (order == null || order.getOrderSn() == null) {
            return;
        }
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, order.getOrderSn()));
        order.setItems(items);
    }

    /**
     * 获取商家订单列表
     */
    @ReadDataSource
    public PageResult<Order> getStoreOrderList(int page, int size, Integer status, Long storeId) {
        Page<Order> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getStoreId, storeId);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.orderByDesc(Order::getCreateTime);
        Page<Order> result = orderMapper.selectPage(pageObj, wrapper);
        result.getRecords().forEach(this::fillOrderItems);
        return PageResult.of(result);
    }

    /**
     * 订单统计
     */
    @ReadDataSource
    public Map<String, Long> getOrderStats(Long userId) {
        Map<String, Long> stats = new java.util.HashMap<>();
        stats.put("unpaid", orderMapper.countByStatus(userId, 0));
        stats.put("unshipped", orderMapper.countByStatus(userId, 1));
        stats.put("shipped", orderMapper.countByStatus(userId, 2));
        stats.put("afterSale", orderMapper.countByStatus(userId, 5));
        return stats;
    }

    // ==================== 售后管理 ====================

    /**
     * 申请售后
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyAfterSale(OrderAfterSale afterSale) {
        Long userId = UserContext.requireUserId();

        Order order = getOrderBySn(afterSale.getOrderSn());
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }

        afterSale.setUserId(userId);
        afterSale.setOrderId(order.getId());
        afterSale.setStoreId(order.getStoreId());
        afterSale.setAfterSaleSn("AS" + generateOrderSn());
        afterSale.setStatus(0); // 待审核
        int inserted = afterSaleMapper.insert(afterSale);
        if (inserted <= 0) {
            throw new BizException("申请售后失败");
        }

        // 更新订单状态为售后中
        order.setStatus(5);
        orderMapper.updateById(order);
    }

    /**
     * 商家售后列表
     */
    @ReadDataSource
    public PageResult<OrderAfterSale> getStoreAfterSaleList(int page, int size, Integer status, Long storeId) {
        Page<OrderAfterSale> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<OrderAfterSale> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(storeId != null, OrderAfterSale::getStoreId, storeId);
        if (status != null) {
            wrapper.eq(OrderAfterSale::getStatus, status);
        }
        wrapper.orderByDesc(OrderAfterSale::getCreateTime);
        Page<OrderAfterSale> result = afterSaleMapper.selectPage(pageObj, wrapper);
        // 批量填充商品名称和图片
        if (CollUtil.isNotEmpty(result.getRecords())) {
            List<Long> itemIds = result.getRecords().stream()
                    .map(OrderAfterSale::getOrderItemId).filter(id -> id != null).distinct().toList();
            if (CollUtil.isNotEmpty(itemIds)) {
                Map<Long, OrderItem> itemMap = orderItemMapper.selectBatchIds(itemIds).stream()
                        .collect(Collectors.toMap(OrderItem::getId, i -> i, (a, b) -> a));
                result.getRecords().forEach(as -> {
                    OrderItem item = itemMap.get(as.getOrderItemId());
                    if (item != null) {
                        as.setProductName(item.getProductName());
                        as.setProductImage(item.getProductImage());
                    }
                });
            }
        }
        return PageResult.of(result);
    }

    /**
     * 商家审核售后申请
     * action: 1=同意, 2=拒绝
     */
    @Transactional
    public void auditAfterSale(Long id, Long storeId, Integer action, String reason) {
        OrderAfterSale sale = afterSaleMapper.selectById(id);
        if (sale == null) {
            throw new BizException("售后单不存在");
        }
        if (!storeId.equals(sale.getStoreId())) {
            throw new BizException("无权操作该售后单");
        }
        if (action == 1) {
            // 同意：仅退款直接完成，退货退款进入待退货
            if (sale.getType() != null && sale.getType() == 0) {
                sale.setStatus(3); // 仅退款 → 已完成
            } else {
                sale.setStatus(1); // 退货退款 → 待退货
            }
        } else if (action == 2) {
            sale.setStatus(4); // 已拒绝
            sale.setRejectReason(reason);
        } else {
            throw new BizException("无效的审核操作");
        }
        afterSaleMapper.updateById(sale);
    }

    // ==================== 统计接口 ====================

    /**
     * 获取总订单数
     */
    @ReadDataSource
    public Long getTotalOrders() {
        return orderMapper.countTotalOrders();
    }

    /**
     * 获取今日订单统计
     */
    @ReadDataSource
    public Map<String, Object> getTodayOrderStats() {
        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("todayOrders", orderMapper.countTodayOrders());
        stats.put("todayRevenue", orderMapper.sumTodayRevenue());
        return stats;
    }

    /**
     * 获取营收统计
     */
    @ReadDataSource
    public Map<String, Object> getRevenueStats() {
        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("totalOrders", orderMapper.countTotalOrders());
        stats.put("totalRevenue", orderMapper.sumTotalRevenue());
        stats.put("todayOrders", orderMapper.countTodayOrders());
        stats.put("todayRevenue", orderMapper.sumTodayRevenue());
        return stats;
    }

    /**
     * 按店铺+时间区间汇总订单数据（供 BillService 生成账单使用）
     *
     * @param storeId   店铺ID
     * @param startTime 起始时间
     * @param endTime   结束时间
     * @return 包含 totalOrderAmount、totalRefundAmount、orderCount 的汇总数据
     */
    @ReadDataSource
    public Map<String, Object> getStoreSummaryByDateRange(Long storeId,
                                                           LocalDateTime startTime,
                                                           LocalDateTime endTime) {
        Map<String, Object> summary = new java.util.HashMap<>();
        summary.put("totalOrderAmount", orderMapper.sumOrderAmountByStoreAndDate(storeId, startTime, endTime));
        summary.put("totalRefundAmount", orderMapper.sumRefundAmountByStoreAndDate(storeId, startTime, endTime));
        summary.put("orderCount", orderMapper.countOrdersByStoreAndDate(storeId, startTime, endTime));
        return summary;
    }

    /**
     * 获取今日访客统计（基于今日下单独立用户数）
     *
     * 说明：项目当前无独立统计服务，以"今日下单独立用户数"作为访客数的下界。
     * 转化率 = 今日订单数 / 今日独立访客数。
     * 后续接入埋点统计服务后，可替换为真实访客数。
     *
     * @param storeId 店铺ID，null 时统计全平台
     */
    @ReadDataSource
    public Map<String, Object> getTodayVisitorStats(Long storeId) {
        Map<String, Object> stats = new java.util.HashMap<>();
        long todayOrders;
        long todayVisitors;
        java.math.BigDecimal todayRevenue;
        if (storeId != null) {
            todayVisitors = orderMapper.countTodayDistinctUsersByStore(storeId);
            todayOrders = orderMapper.countOrdersByStoreAndDate(
                    storeId, LocalDateTime.now().withHour(0).withMinute(0).withSecond(0),
                    LocalDateTime.now().withHour(23).withMinute(59).withSecond(59));
            todayRevenue = orderMapper.sumTodayRevenueByStore(storeId);
        } else {
            todayVisitors = orderMapper.countTodayDistinctUsers();
            todayOrders = orderMapper.countTodayOrders();
            todayRevenue = orderMapper.sumTodayRevenue();
        }
        stats.put("todayVisitors", todayVisitors);
        stats.put("todayOrders", todayOrders);
        stats.put("todayRevenue", todayRevenue);
        // 转化率 = 今日订单数 / 今日访客数（访客数为0时转化率为0）
        double conversionRate = todayVisitors > 0 ? (double) todayOrders / todayVisitors : 0.0;
        stats.put("conversionRate", conversionRate);
        return stats;
    }

    private Order getOrderBySn(String orderSn) {
        return orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getOrderSn, orderSn));
    }

    /**
     * 商家仪表盘图表数据：近30天每日销量与营收
     */
    @ReadDataSource
    public Map<String, Object> getStoreSalesTrend(Long storeId, int days) {
        LocalDateTime endTime = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        LocalDateTime startTime = endTime.minusDays(days - 1).withHour(0).withMinute(0).withSecond(0);
        List<Map<String, Object>> rows = orderMapper.dailySalesByStore(storeId, startTime, endTime);
        // 补全无数据的日期为0
        Map<String, Map<String, Object>> dateMap = new java.util.LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            dateMap.put(String.valueOf(r.get("date")), r);
        }
        List<String> dates = new java.util.ArrayList<>();
        List<Long> orderCounts = new java.util.ArrayList<>();
        List<BigDecimal> revenues = new java.util.ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            java.time.LocalDate d = java.time.LocalDate.now().minusDays(i);
            String key = d.toString();
            dates.add(d.getMonthValue() + "/" + d.getDayOfMonth());
            Map<String, Object> r = dateMap.get(key);
            orderCounts.add(r != null ? ((Number) r.get("orderCount")).longValue() : 0L);
            revenues.add(r != null ? new BigDecimal(String.valueOf(r.get("revenue"))) : BigDecimal.ZERO);
        }
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("dates", dates);
        result.put("orderCounts", orderCounts);
        result.put("revenues", revenues);
        return result;
    }

    /**
     * 商家仪表盘图表数据：订单状态分布
     */
    @ReadDataSource
    public List<Map<String, Object>> getStoreOrderStatusDist(Long storeId) {
        return orderMapper.orderStatusDistByStore(storeId);
    }

    /**
     * 全平台近N天每日订单与营收趋势（供运营大盘使用，含补零）
     */
    @ReadDataSource
    public Map<String, Object> getPlatformSalesTrend(int days) {
        LocalDateTime endTime = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        LocalDateTime startTime = endTime.minusDays(days - 1).withHour(0).withMinute(0).withSecond(0);
        List<Map<String, Object>> rows = orderMapper.dailySales(startTime, endTime);
        Map<String, Map<String, Object>> dateMap = new java.util.LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            dateMap.put(String.valueOf(r.get("date")), r);
        }
        List<String> dates = new java.util.ArrayList<>();
        List<Long> orderCounts = new java.util.ArrayList<>();
        List<BigDecimal> revenues = new java.util.ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            java.time.LocalDate d = java.time.LocalDate.now().minusDays(i);
            String key = d.toString();
            dates.add(d.getMonthValue() + "/" + d.getDayOfMonth());
            Map<String, Object> r = dateMap.get(key);
            orderCounts.add(r != null ? ((Number) r.get("orderCount")).longValue() : 0L);
            revenues.add(r != null ? new BigDecimal(String.valueOf(r.get("revenue"))) : BigDecimal.ZERO);
        }
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("dates", dates);
        result.put("orderCounts", orderCounts);
        result.put("revenues", revenues);
        return result;
    }

    /**
     * 全平台支付方式分布（供运营大盘使用）
     * payType: 0微信 1支付宝 2余额
     */
    @ReadDataSource
    public List<Map<String, Object>> getPayTypeDistribution() {
        return orderMapper.payTypeDistribution();
    }

    /**
     * 按店铺统计总订单数与总营收（供商家仪表盘使用，区别于全平台的 getRevenueStats）
     */
    @ReadDataSource
    public Map<String, Object> getStoreRevenueStats(Long storeId) {
        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("totalOrders", orderMapper.countTotalOrdersByStore(storeId));
        stats.put("totalRevenue", orderMapper.sumTotalRevenueByStore(storeId));
        return stats;
    }

    private String generateOrderSn() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int seq = SEQUENCE.incrementAndGet() % 10000;
        return dateStr + String.format("%04d", seq) + SNOWFLAKE.nextIdStr().substring(14);
    }

    /** 商家结算对账（简化实现，从订单表聚合） */
    @ReadDataSource
    public PageResult<Map<String, Object>> getStoreReconciliation(Long storeId, int page, int size,
                                                                   String startDate, String endDate, String status) {
        // 简化：按月汇总订单金额
        Map<String, Object> stats = orderMapper.sumByStoreAndDate(storeId, startDate, endDate);
        Number orderCount = stats != null ? (Number) stats.getOrDefault("orderCount", 0) : 0;
        Number totalAmount = stats != null ? (Number) stats.getOrDefault("totalAmount", 0.0) : 0.0;
        Number refundAmount = stats != null ? (Number) stats.getOrDefault("refundAmount", 0.0) : 0.0;
        // 简化：平台抽成 5%，手续费 1%
        BigDecimal commission = new BigDecimal(totalAmount.toString()).multiply(new BigDecimal("0.05"));
        BigDecimal fee = new BigDecimal(totalAmount.toString()).multiply(new BigDecimal("0.01"));
        BigDecimal settlementAmount = new BigDecimal(totalAmount.toString())
                .subtract(commission).subtract(fee).subtract(new BigDecimal(refundAmount.toString()));

        Map<String, Object> record = Map.of(
            "settleSn", "SETTLE-" + storeId + "-" + (startDate != null ? startDate : "all"),
            "period", (startDate != null ? startDate : "全部") + " ~ " + (endDate != null ? endDate : "至今"),
            "orderCount", orderCount,
            "totalAmount", totalAmount,
            "commission", commission,
            "fee", fee,
            "settlementAmount", settlementAmount,
            "status", "pending",
            "settleTime", "-"
        );

        PageResult<Map<String, Object>> result = new PageResult<>();
        result.setRecords(List.of(record));
        result.setTotal(1);
        result.setCurrent(page);
        result.setSize(size);
        result.setPages(1);
        return result;
    }
}
