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
import com.maket.common.result.R;
import com.maket.common.utils.RedisUtil;
import com.maket.common.utils.UserContext;
import com.maket.order.dto.CreateOrderDTO;
import com.maket.order.entity.Order;
import com.maket.order.entity.OrderAfterSale;
import com.maket.order.entity.OrderItem;
import com.maket.order.feign.CartFeign;
import com.maket.order.feign.MarketingFeign;
import com.maket.order.feign.PayFeign;
import com.maket.order.feign.PointsFeign;
import com.maket.order.feign.ProductFeign;
import com.maket.order.mapper.OrderAfterSaleMapper;
import com.maket.order.mapper.OrderItemMapper;
import com.maket.order.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.redisson.api.RLock;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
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
    private final CartFeign cartFeign;
    private final PayFeign payFeign;

    private static final String CANCEL_PENDING = "order:cancel-pending:";

    private static final Snowflake SNOWFLAKE = IdUtil.getSnowflake(1, 1);
    private static final AtomicInteger SEQUENCE = new AtomicInteger(0);

    /**
     * 创建订单（核心方法，高并发优化：主表同步插入 + 明细/库存/延迟取消MQ异步处理）
     * 注意：不再使用 @Transactional 包裹，避免事务内 Feign 调用 + MQ 发送
     */
    public Order createOrder(CreateOrderDTO dto) {
        Long userId = UserContext.requireUserId();
        String orderSn = generateOrderSn();
        String idempotentKey = "order:idempotent:" + userId + ":" + dto.getIdempotentToken();
        RLock idempotentLock = redisUtil.tryGetLock(idempotentKey, 0, 30, TimeUnit.MINUTES);
        if (idempotentLock == null) {
            throw new BizException("请勿重复提交订单");
        }
        boolean persisted = false;
        try {
            Order order = buildOrder(dto, userId, orderSn);
            int inserted = orderMapper.insert(order);
            if (inserted <= 0) {
                throw new BizException("创建订单失败");
            }
            persisted = true;
            try {
                com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
                Map<String, Object> payload = new HashMap<>();
                payload.put("orderSn", orderSn);
                payload.put("orderId", order.getId());
                payload.put("items", dto.getItems());
                rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_CREATE, objectMapper.writeValueAsString(payload));
            } catch (Exception e) {
                log.error("发送订单创建MQ失败, orderSn={}", orderSn, e);
                onOrderCreated(orderSn, order.getId(), dto.getItems());
            }
            redisUtil.set(RedisKeyConst.ORDER_KEY + orderSn, order.getId().toString(), 2, TimeUnit.HOURS);
            log.info("创建订单成功, orderSn={}, userId={}, payAmount={}", orderSn, userId, order.getPayAmount());
            return order;
        } catch (RuntimeException ex) {
            Order latest = persisted ? getOrderBySn(orderSn) : null;
            if (!persisted || (latest != null && latest.getStatus() != null && latest.getStatus() == 4)) {
                redisUtil.unlock(idempotentLock);
            }
            throw ex;
        }
    }

    private Order buildOrder(CreateOrderDTO dto, Long userId, String orderSn) {
        Order order = new Order();
        order.setOrderSn(orderSn);
        order.setUserId(userId);
        order.setStatus(0);
        order.setOrderType(dto.getOrderType() != null ? dto.getOrderType() : 0);
        order.setSource(dto.getSource() != null ? dto.getSource() : 0);
        order.setRemark(dto.getRemark());
        order.setReceiverName(dto.getReceiverName());
        order.setReceiverPhone(dto.getReceiverPhone());
        order.setReceiverProvince(dto.getReceiverProvince());
        order.setReceiverCity(dto.getReceiverCity());
        order.setReceiverDistrict(dto.getReceiverDistrict());
        order.setReceiverDetailAddress(dto.getReceiverDetailAddress());

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal freight = BigDecimal.ZERO;
        Long orderStoreId = null;
        String orderStoreName = null;
        for (CreateOrderDTO.OrderItemDTO itemDTO : dto.getItems()) {
            if (itemDTO.getSkuId() == null || itemDTO.getQuantity() == null || itemDTO.getQuantity() < 1) {
                throw new BizException("商品信息不完整");
            }
            R<Map<String, Object>> quoteR = productFeign.getSkuQuote(itemDTO.getSkuId());
            if (quoteR == null || !quoteR.isSuccess() || quoteR.getData() == null) {
                throw new BizException(quoteR != null && quoteR.getMsg() != null ? quoteR.getMsg() : "商品不存在或已下架");
            }
            Map<String, Object> quote = quoteR.getData();
            BigDecimal price = money(quote.get("price"));
            itemDTO.setPrice(price);
            itemDTO.setSpuId(asLong(quote.get("spuId")));
            if (quote.get("productName") != null) {
                itemDTO.setProductName(String.valueOf(quote.get("productName")));
            }
            if (quote.get("image") != null) {
                itemDTO.setProductImage(String.valueOf(quote.get("image")));
            }
            if (quote.get("specValues") != null) {
                itemDTO.setSkuSpec(String.valueOf(quote.get("specValues")));
            }
            Long storeId = asLong(quote.get("storeId"));
            if (storeId != null) {
                itemDTO.setStoreId(storeId);
            }
            BigDecimal fee = moneyOrZero(quote.get("freightFee"));
            if (fee.compareTo(freight) > 0) {
                freight = fee;
            }
            totalAmount = totalAmount.add(price.multiply(BigDecimal.valueOf(itemDTO.getQuantity())));
            if (orderStoreId == null && itemDTO.getStoreId() != null) {
                orderStoreId = itemDTO.getStoreId();
                orderStoreName = itemDTO.getStoreName();
            }
        }
        order.setStoreId(orderStoreId);
        order.setStoreName(orderStoreName);
        order.setTotalAmount(totalAmount);
        order.setFreightAmount(freight);
        BigDecimal couponAmount = BigDecimal.ZERO;
        if (dto.getCouponId() != null) {
            R<BigDecimal> couponR = marketingFeign.previewCoupon(dto.getCouponId(), totalAmount, userId);
            if (couponR == null || !couponR.isSuccess() || couponR.getData() == null) {
                throw new BizException(couponR != null && couponR.getMsg() != null ? couponR.getMsg() : "优惠券不可用");
            }
            couponAmount = couponR.getData();
        }
        BigDecimal redPacketAmount = BigDecimal.ZERO;
        if (dto.getRedPacketId() != null) {
            R<BigDecimal> redR = marketingFeign.previewRedPacket(dto.getRedPacketId(), totalAmount, userId);
            if (redR == null || !redR.isSuccess() || redR.getData() == null) {
                throw new BizException(redR != null && redR.getMsg() != null ? redR.getMsg() : "红包不可用");
            }
            redPacketAmount = redR.getData();
        }
        BigDecimal fullReduction = BigDecimal.ZERO;
        R<BigDecimal> fullR = marketingFeign.calculateFullReduction(totalAmount, orderStoreId);
        if (fullR != null && fullR.isSuccess() && fullR.getData() != null) {
            fullReduction = fullR.getData();
        }
        BigDecimal payAmount = totalAmount.add(freight).subtract(couponAmount).subtract(redPacketAmount).subtract(fullReduction);
        if (payAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("优惠金额超过商品金额");
        }
        order.setCouponId(dto.getCouponId());
        order.setCouponAmount(couponAmount);
        order.setRedPacketId(dto.getRedPacketId());
        order.setRedPacketAmount(redPacketAmount);
        order.setFullReductionAmount(fullReduction);
        order.setDiscountAmount(couponAmount.add(redPacketAmount).add(fullReduction));
        order.setPayAmount(payAmount.setScale(2, RoundingMode.HALF_UP));
        return order;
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
        if (order.getStatus() != null && order.getStatus() == 1) {
            return;
        }
        if (order.getStatus() == null || order.getStatus() != 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_ERROR);
        }
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, orderSn));
        if (items == null || items.isEmpty()) {
            throw new BizException("订单明细未生成");
        }
        boolean presale = order.getOrderType() != null && order.getOrderType() == 3;
        if (!presale) {
            for (OrderItem item : items) {
                R<Void> confirmed = productFeign.confirmStock(item.getSkuId(), item.getQuantity());
                if (confirmed == null || !confirmed.isSuccess()) {
                    throw new BizException("确认库存失败");
                }
            }
        }
        if (order.getCouponId() != null) {
            R<BigDecimal> used = marketingFeign.useCoupon(order.getCouponId(), order.getTotalAmount(), order.getUserId());
            if (used == null || !used.isSuccess()) {
                throw new BizException(used != null && used.getMsg() != null ? used.getMsg() : "优惠券核销失败");
            }
        }
        if (order.getRedPacketId() != null) {
            R<BigDecimal> used = marketingFeign.useRedPacket(order.getRedPacketId(), order.getTotalAmount(), order.getUserId());
            if (used == null || !used.isSuccess()) {
                throw new BizException(used != null && used.getMsg() != null ? used.getMsg() : "红包核销失败");
            }
        }
        order.setStatus(1);
        order.setPaySn(paySn);
        order.setPayType(payType);
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);

        try {
            pointsFeign.rewardPoints(order.getUserId(), order.getId(), order.getPayAmount());
        } catch (Exception e) {
            log.warn("购物积分奖励失败, userId={}, orderId={}", order.getUserId(), order.getId(), e);
        }
        try {
            String jsonMsg = String.format("{\"userId\":%d,\"orderSn\":\"%s\",\"payAmount\":%s}",
                    order.getUserId(), orderSn, order.getPayAmount().toPlainString());
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_PAY, jsonMsg);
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
        redisUtil.set(CANCEL_PENDING + orderSn, "1", 2, TimeUnit.HOURS);
        order.setStatus(4); // 已取消
        order.setCancelTime(LocalDateTime.now());
        order.setCancelReason(reason);
        orderMapper.updateById(order);
        releaseLockedStock(order);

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
        if (order == null || order.getStoreId() == null || !order.getStoreId().equals(storeId)) {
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
        stats.put("completed", orderMapper.countByStatus(userId, 3));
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
        if (order.getStatus() == null || (order.getStatus() != 1 && order.getStatus() != 2 && order.getStatus() != 3)) {
            throw new BizException("当前订单状态不能申请售后");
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
        Order order = getOrderBySn(sale.getOrderSn());
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (action == 1) {
            BigDecimal refundAmount = order.getPayAmount() == null ? BigDecimal.ZERO : order.getPayAmount();
            R<Void> refunded = payFeign.refund(order.getOrderSn(), refundAmount, reason == null ? "售后退款" : reason);
            if (refunded == null || !refunded.isSuccess()) {
                throw new BizException(refunded != null && refunded.getMsg() != null ? refunded.getMsg() : "退款失败");
            }
            List<OrderItem> items = orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, order.getOrderSn()));
            if (items != null) {
                for (OrderItem item : items) {
                    R<Void> restored = productFeign.restoreStock(item.getSkuId(), item.getQuantity());
                    if (restored == null || !restored.isSuccess()) {
                        throw new BizException("回补库存失败");
                    }
                }
            }
            sale.setStatus(3);
            sale.setRefundAmount(refundAmount);
            order.setStatus(4);
            order.setCancelTime(LocalDateTime.now());
            order.setCancelReason("售后退款");
            orderMapper.updateById(order);
        } else if (action == 2) {
            sale.setStatus(4);
            sale.setRejectReason(reason);
            order.setStatus(previousStatus(order));
            orderMapper.updateById(order);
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

    public Map<String, Object> getPayInfo(String orderSn) {
        Order order = getOrderBySn(orderSn);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        Map<String, Object> info = new HashMap<>();
        info.put("orderSn", order.getOrderSn());
        info.put("userId", order.getUserId());
        info.put("status", order.getStatus());
        info.put("payAmount", order.getPayAmount());
        info.put("remark", order.getRemark());
        return info;
    }

    public Order createPresaleDeposit(Long activityId, Long productId, BigDecimal deposit, String productName) {
        Long userId = UserContext.requireUserId();
        if (activityId == null || deposit == null || deposit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("预售定金参数不正确");
        }
        Order order = new Order();
        order.setOrderSn(generateOrderSn());
        order.setUserId(userId);
        order.setOrderType(3);
        order.setStatus(0);
        order.setSource(0);
        order.setTotalAmount(deposit);
        order.setPayAmount(deposit);
        order.setFreightAmount(BigDecimal.ZERO);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setCouponAmount(BigDecimal.ZERO);
        order.setRedPacketAmount(BigDecimal.ZERO);
        order.setFullReductionAmount(BigDecimal.ZERO);
        order.setRemark("预售定金-" + activityId);
        orderMapper.insert(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setOrderSn(order.getOrderSn());
        item.setSpuId(productId);
        item.setProductName(productName != null ? productName : "预售商品");
        item.setPrice(deposit);
        item.setQuantity(1);
        item.setTotalPrice(deposit);
        item.setIsRefund(0);
        orderItemMapper.insert(item);
        scheduleTimeout(order.getOrderSn());
        return order;
    }

    public void openFinalPayment(Long orderId, Long activityId, BigDecimal finalAmount) {
        Long userId = UserContext.requireUserId();
        Order order = orderMapper.selectById(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (order.getOrderType() == null || order.getOrderType() != 3) {
            throw new BizException("不是预售订单");
        }
        if (order.getRemark() == null || !order.getRemark().equals("预售定金-" + activityId)) {
            throw new BizException("不是该活动的定金订单");
        }
        if (order.getStatus() == null || order.getStatus() != 1) {
            throw new BizException("请先支付定金");
        }
        if (finalAmount == null || finalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("尾款金额不正确");
        }
        order.setTotalAmount(order.getTotalAmount().add(finalAmount));
        order.setPayAmount(finalAmount);
        order.setStatus(0);
        order.setPaySn(null);
        order.setPayTime(null);
        order.setPayType(null);
        order.setRemark("预售尾款-" + activityId);
        orderMapper.updateById(order);
        scheduleFinalTimeout(order.getOrderSn());
    }

    /**
     * 超时未支付关单。已支付或已取消则直接返回。
     */
    public void systemCancelIfUnpaid(String orderSn) {
        Order order = getOrderBySn(orderSn);
        if (order == null || order.getStatus() == null || order.getStatus() != 0) {
            return;
        }
        if (order.getRemark() != null && order.getRemark().startsWith("预售尾款-")) {
            return;
        }
        order.setStatus(4);
        order.setCancelTime(LocalDateTime.now());
        order.setCancelReason("超时未支付");
        orderMapper.updateById(order);
        releaseLockedStock(order);
    }

    /**
     * 尾款超时关单。定金阶段的延迟消息不会走到这里。
     */
    public void systemCancelFinal(String orderSn) {
        Order order = getOrderBySn(orderSn);
        if (order == null || order.getStatus() == null || order.getStatus() != 0) {
            return;
        }
        if (order.getRemark() == null || !order.getRemark().startsWith("预售尾款-")) {
            return;
        }
        order.setStatus(4);
        order.setCancelTime(LocalDateTime.now());
        order.setCancelReason("尾款超时未支付");
        orderMapper.updateById(order);
    }

    /**
     * 写入明细、锁定库存、清购物车，并投递 30 分钟关单消息。
     */
    public void onOrderCreated(String orderSn, Long orderId, List<CreateOrderDTO.OrderItemDTO> items) {
        if ("1".equals(redisUtil.get(CANCEL_PENDING + orderSn))) {
            log.info("订单已标记取消，跳过锁库存, orderSn={}", orderSn);
            return;
        }
        Order order = getOrderBySn(orderSn);
        if (order == null || order.getStatus() == null || order.getStatus() != 0) {
            return;
        }
        Long itemCount = orderItemMapper.selectCount(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, orderSn));
        if (itemCount != null && itemCount > 0) {
            scheduleTimeout(orderSn);
            return;
        }
        List<Long> lockedSku = new ArrayList<>();
        List<Integer> lockedQty = new ArrayList<>();
        try {
            for (CreateOrderDTO.OrderItemDTO itemDTO : items) {
                OrderItem item = new OrderItem();
                item.setOrderId(orderId);
                item.setOrderSn(orderSn);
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
            for (CreateOrderDTO.OrderItemDTO itemDTO : items) {
                R<Void> locked = productFeign.lockStock(itemDTO.getSkuId(), itemDTO.getQuantity());
                if (locked == null || !locked.isSuccess()) {
                    throw new BizException(locked != null && locked.getMsg() != null ? locked.getMsg() : "库存不足");
                }
                lockedSku.add(itemDTO.getSkuId());
                lockedQty.add(itemDTO.getQuantity());
            }
        } catch (RuntimeException ex) {
            for (int i = 0; i < lockedSku.size(); i++) {
                try {
                    productFeign.unlockStock(lockedSku.get(i), lockedQty.get(i));
                } catch (Exception unlockEx) {
                    log.warn("回滚已锁库存失败, skuId={}", lockedSku.get(i), unlockEx);
                }
            }
            Order latest = getOrderBySn(orderSn);
            if (latest != null && latest.getStatus() != null && latest.getStatus() == 0) {
                latest.setStatus(4);
                latest.setCancelTime(LocalDateTime.now());
                latest.setCancelReason("库存锁定失败");
                orderMapper.updateById(latest);
            }
            throw ex;
        }
        if ("1".equals(redisUtil.get(CANCEL_PENDING + orderSn))) {
            for (int i = 0; i < lockedSku.size(); i++) {
                productFeign.unlockStock(lockedSku.get(i), lockedQty.get(i));
            }
            return;
        }
        List<Long> skuIds = new ArrayList<>();
        for (CreateOrderDTO.OrderItemDTO itemDTO : items) {
            skuIds.add(itemDTO.getSkuId());
        }
        try {
            cartFeign.removeAfterOrder(order.getUserId(), skuIds);
        } catch (Exception e) {
            log.warn("清理购物车失败, orderSn={}", orderSn, e);
        }
        scheduleTimeout(orderSn);
    }

    public void scheduleTimeout(String orderSn) {
        sendTimeout(orderSn);
    }

    private void scheduleFinalTimeout(String orderSn) {
        sendTimeout("FINAL:" + orderSn);
    }

    private void sendTimeout(String payload) {
        try {
            rocketMQTemplate.syncSend(MqConst.TOPIC_ORDER_TIMEOUT,
                    MessageBuilder.withPayload(payload).build(), 3000, 16);
        } catch (Exception e) {
            log.warn("发送订单超时延迟消息失败, payload={}", payload, e);
        }
    }

    private void releaseLockedStock(Order order) {
        if (order.getOrderType() != null && order.getOrderType() == 3) {
            if (order.getRemark() != null && order.getRemark().startsWith("预售定金-")) {
                try {
                    Long activityId = Long.parseLong(order.getRemark().substring("预售定金-".length()));
                    R<Void> restored = marketingFeign.restorePresaleStock(activityId);
                    if (restored == null || !restored.isSuccess()) {
                        log.warn("回补预售库存失败, activityId={}", activityId);
                    }
                } catch (NumberFormatException e) {
                    log.warn("预售活动编号无法解析, remark={}", order.getRemark());
                }
            }
            return;
        }
        List<OrderItem> cancelItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderSn, order.getOrderSn()));
        if (cancelItems != null) {
            for (OrderItem item : cancelItems) {
                R<Void> unlocked = productFeign.unlockStock(item.getSkuId(), item.getQuantity());
                if (unlocked == null || !unlocked.isSuccess()) {
                    log.warn("释放库存失败, skuId={}, msg={}", item.getSkuId(), unlocked == null ? null : unlocked.getMsg());
                }
            }
        }
        if (order.getOrderType() != null && order.getOrderType() == 1 && order.getRemark() != null
                && order.getRemark().startsWith("秒杀活动-")) {
            try {
                Long activityId = Long.parseLong(order.getRemark().substring("秒杀活动-".length()));
                R<Void> restored = marketingFeign.restoreSeckillStock(activityId);
                if (restored == null || !restored.isSuccess()) {
                    log.warn("回补秒杀库存失败, activityId={}", activityId);
                }
            } catch (NumberFormatException e) {
                log.warn("秒杀活动编号无法解析, remark={}", order.getRemark());
            }
        }
    }

    private int previousStatus(Order order) {
        if (order.getReceiveTime() != null || order.getCompleteTime() != null) {
            return 3;
        }
        if (order.getDeliveryTime() != null) {
            return 2;
        }
        return 1;
    }

    private BigDecimal moneyOrZero(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal money(Object value) {
        if (value == null) {
            throw new BizException("商品价格缺失");
        }
        return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        String text = value.toString();
        if (text.isBlank() || "null".equals(text)) {
            return null;
        }
        return Long.parseLong(text);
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
                .subtract(commission).subtract(fee);

        Map<String, Object> record = Map.of(
            "settleSn", "SETTLE-" + storeId + "-" + (startDate != null ? startDate : "all"),
            "period", (startDate != null ? startDate : "全部") + " ~ " + (endDate != null ? endDate : "至今"),
            "orderCount", orderCount,
            "totalAmount", totalAmount,
            "commission", commission,
            "fee", fee,
            "refundAmount", refundAmount,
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
