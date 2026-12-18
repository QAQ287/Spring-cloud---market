package com.maket.order.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maket.common.constant.MqConst;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.result.R;
import com.maket.common.utils.RedisUtil;
import com.maket.order.entity.Order;
import com.maket.order.entity.OrderItem;
import com.maket.order.feign.MarketingFeign;
import com.maket.order.feign.ProductFeign;
import com.maket.order.mapper.OrderItemMapper;
import com.maket.order.mapper.OrderMapper;
import com.maket.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀订单消费者。成功后才写入完成标记；失败时回补秒杀库存并取消订单。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_SECKILL,
        consumerGroup = "maket-order-seckill-consumer")
public class SeckillOrderConsumer implements RocketMQListener<String> {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductFeign productFeign;
    private final MarketingFeign marketingFeign;
    private final RedisUtil redisUtil;
    private final OrderService orderService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        log.info("收到秒杀订单消息: {}", message);
        Long activityId = null;
        try {
            JsonNode json = objectMapper.readTree(message);
            Long userId = json.get("userId").asLong();
            activityId = json.get("activityId").asLong();
            Long skuId = json.get("skuId").asLong();
            int quantity = json.get("quantity").asInt();
            BigDecimal seckillPrice = new BigDecimal(json.get("seckillPrice").asText());
            Long storeId = json.has("storeId") && !json.get("storeId").isNull() ? json.get("storeId").asLong() : null;

            String doneKey = "seckill:order:done:" + activityId + ":" + userId;
            if (redisUtil.get(doneKey) != null) {
                log.info("秒杀订单已完成, userId={}, activityId={}", userId, activityId);
                return;
            }

            Order order = new Order();
            String orderSn = "SK" + System.currentTimeMillis() + userId;
            order.setOrderSn(orderSn);
            order.setUserId(userId);
            order.setStatus(0);
            order.setOrderType(1);
            order.setSource(0);
            order.setStoreId(storeId);
            order.setTotalAmount(seckillPrice.multiply(BigDecimal.valueOf(quantity)));
            order.setPayAmount(seckillPrice.multiply(BigDecimal.valueOf(quantity)));
            order.setFreightAmount(BigDecimal.ZERO);
            order.setDiscountAmount(BigDecimal.ZERO);
            order.setCouponAmount(BigDecimal.ZERO);
            order.setRedPacketAmount(BigDecimal.ZERO);
            order.setFullReductionAmount(BigDecimal.ZERO);
            order.setRemark("秒杀活动-" + activityId);
            orderMapper.insert(order);

            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setOrderSn(orderSn);
            item.setSkuId(skuId);
            item.setProductName("秒杀商品");
            item.setPrice(seckillPrice);
            item.setQuantity(quantity);
            item.setTotalPrice(seckillPrice.multiply(BigDecimal.valueOf(quantity)));
            item.setStoreId(storeId);
            item.setIsRefund(0);
            orderItemMapper.insert(item);

            R<Void> locked = productFeign.lockStock(skuId, quantity);
            if (locked == null || !locked.isSuccess()) {
                marketingFeign.restoreSeckillStock(activityId);
                order.setStatus(4);
                order.setCancelReason("秒杀库存锁定失败");
                orderMapper.updateById(order);
                redisUtil.set(doneKey, orderSn, 24, TimeUnit.HOURS);
                log.warn("秒杀订单锁定库存失败, orderSn={}", orderSn);
                return;
            }

            redisUtil.set(RedisKeyConst.ORDER_KEY + orderSn, order.getId().toString(), 2, TimeUnit.HOURS);
            redisUtil.set(doneKey, orderSn, 24, TimeUnit.HOURS);
            orderService.scheduleTimeout(orderSn);
            log.info("秒杀订单创建成功, orderSn={}, userId={}, activityId={}", orderSn, userId, activityId);
        } catch (Exception e) {
            log.error("处理秒杀订单消息失败: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}
