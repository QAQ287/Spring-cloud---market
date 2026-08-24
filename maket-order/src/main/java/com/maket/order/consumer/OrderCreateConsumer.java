package com.maket.order.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maket.common.constant.MqConst;
import com.maket.order.dto.CreateOrderDTO;
import com.maket.order.entity.OrderItem;
import com.maket.order.feign.ProductFeign;
import com.maket.order.mapper.OrderItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 订单创建消费者 - 异步处理订单明细 + 锁库存 + 发送延迟取消消息
 * 消息格式: {"orderSn":"xxx","orderId":1,"items":[{...}]}
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_ORDER_CREATE,
        consumerGroup = "maket-order-create-consumer")
public class OrderCreateConsumer implements RocketMQListener<String> {

    private final OrderItemMapper orderItemMapper;
    private final ProductFeign productFeign;
    private final RocketMQTemplate rocketMQTemplate;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        log.info("收到订单创建消息: {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            String orderSn = json.get("orderSn").asText();
            Long orderId = json.get("orderId").asLong();
            JsonNode itemsNode = json.get("items");

            // 1. 保存订单明细
            for (JsonNode itemNode : itemsNode) {
                OrderItem item = new OrderItem();
                item.setOrderId(orderId);
                item.setOrderSn(orderSn);
                item.setSpuId(itemNode.has("spuId") ? itemNode.get("spuId").asLong() : null);
                item.setSkuId(itemNode.has("skuId") ? itemNode.get("skuId").asLong() : null);
                item.setProductName(itemNode.has("productName") ? itemNode.get("productName").asText() : null);
                item.setProductImage(itemNode.has("productImage") ? itemNode.get("productImage").asText() : null);
                item.setSkuSpec(itemNode.has("skuSpec") ? itemNode.get("skuSpec").asText() : null);
                item.setPrice(new BigDecimal(itemNode.get("price").asText()));
                item.setQuantity(itemNode.get("quantity").asInt());
                item.setTotalPrice(new BigDecimal(itemNode.get("price").asText())
                        .multiply(BigDecimal.valueOf(itemNode.get("quantity").asInt())));
                item.setStoreId(itemNode.has("storeId") ? itemNode.get("storeId").asLong() : null);
                item.setIsRefund(0);
                orderItemMapper.insert(item);
            }

            // 2. 锁定库存（调用商品服务，内部已优化为 Redis 预扣）
            for (JsonNode itemNode : itemsNode) {
                if (itemNode.has("skuId") && itemNode.has("quantity")) {
                    try {
                        productFeign.lockStock(itemNode.get("skuId").asLong(), itemNode.get("quantity").asInt());
                    } catch (Exception e) {
                        log.warn("异步锁定库存失败, orderSn={}, skuId={}", orderSn, itemNode.get("skuId"), e);
                    }
                }
            }

            // 3. 发送延迟消息（30分钟未支付自动取消）
            try {
                rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_TIMEOUT + ":delay", orderSn);
            } catch (Exception e) {
                log.warn("发送订单超时延迟消息失败, orderSn={}", orderSn, e);
            }

            log.info("订单异步处理完成, orderSn={}", orderSn);
        } catch (Exception e) {
            log.error("处理订单创建消息失败: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}
