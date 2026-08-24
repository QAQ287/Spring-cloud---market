package com.maket.order.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maket.common.constant.MqConst;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.utils.RedisUtil;
import com.maket.order.entity.Order;
import com.maket.order.entity.OrderItem;
import com.maket.order.feign.ProductFeign;
import com.maket.order.mapper.OrderItemMapper;
import com.maket.order.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.redisson.api.RLock;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀订单消费者 - 异步创建秒杀订单
 * 消息格式: {"userId":1,"activityId":1,"skuId":1,"quantity":1,"seckillPrice":9.90}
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
    private final RedisUtil redisUtil;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        log.info("收到秒杀订单消息: {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            Long userId = json.get("userId").asLong();
            Long activityId = json.get("activityId").asLong();
            Long skuId = json.get("skuId").asLong();
            int quantity = json.get("quantity").asInt();
            BigDecimal seckillPrice = new BigDecimal(json.get("seckillPrice").asText());

            // 幂等校验：Redisson 锁固定租约 24h，防止重复消费
            String idempotentKey = "seckill:order:" + activityId + ":" + userId;
            RLock idempotentLock = redisUtil.tryGetLock(idempotentKey, 0, 24, java.util.concurrent.TimeUnit.HOURS);
            if (idempotentLock == null) {
                log.warn("秒杀订单已处理过, userId={}, activityId={}", userId, activityId);
                return;
            }

            // 构建秒杀订单
            Order order = new Order();
            String orderSn = "SK" + System.currentTimeMillis() + userId;
            order.setOrderSn(orderSn);
            order.setUserId(userId);
            order.setStatus(0); // 待付款
            order.setOrderType(2); // 秒杀订单
            order.setSource(0);
            order.setTotalAmount(seckillPrice.multiply(BigDecimal.valueOf(quantity)));
            order.setPayAmount(seckillPrice.multiply(BigDecimal.valueOf(quantity)));
            order.setFreightAmount(BigDecimal.ZERO);
            order.setDiscountAmount(BigDecimal.ZERO);
            order.setCouponAmount(BigDecimal.ZERO);
            order.setRedPacketAmount(BigDecimal.ZERO);
            order.setFullReductionAmount(BigDecimal.ZERO);
            order.setRemark("秒杀活动-" + activityId);
            orderMapper.insert(order);

            // 构建订单明细
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setOrderSn(orderSn);
            item.setSkuId(skuId);
            item.setProductName("秒杀商品");
            item.setPrice(seckillPrice);
            item.setQuantity(quantity);
            item.setTotalPrice(seckillPrice.multiply(BigDecimal.valueOf(quantity)));
            item.setIsRefund(0);
            orderItemMapper.insert(item);

            // 锁定商品库存（调用商品服务）
            try {
                productFeign.lockStock(skuId, quantity);
            } catch (Exception e) {
                log.warn("秒杀订单锁定库存失败, orderSn={}, skuId={}", orderSn, skuId, e);
                // 不抛异常，库存由延迟消息兜底处理
            }

            // 缓存订单号供前端查询
            redisUtil.set(RedisKeyConst.ORDER_KEY + orderSn, order.getId().toString(),
                    2, java.util.concurrent.TimeUnit.HOURS);

            log.info("秒杀订单创建成功, orderSn={}, userId={}, activityId={}", orderSn, userId, activityId);
        } catch (Exception e) {
            log.error("处理秒杀订单消息失败: {}", message, e);
            // 抛出异常触发 RocketMQ 重试
            throw new RuntimeException(e);
        }
    }
}
