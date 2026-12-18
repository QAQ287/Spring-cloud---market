package com.maket.order.consumer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maket.common.constant.MqConst;
import com.maket.order.dto.CreateOrderDTO;
import com.maket.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.List;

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

    private final OrderService orderService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        log.info("收到订单创建消息: {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            String orderSn = json.get("orderSn").asText();
            Long orderId = json.get("orderId").asLong();
            List<CreateOrderDTO.OrderItemDTO> items = objectMapper.convertValue(
                    json.get("items"), new TypeReference<List<CreateOrderDTO.OrderItemDTO>>() {});
            orderService.onOrderCreated(orderSn, orderId, items);
        } catch (Exception e) {
            log.error("处理订单创建消息失败: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}
