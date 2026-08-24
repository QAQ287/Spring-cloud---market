package com.maket.product.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maket.common.constant.MqConst;
import com.maket.product.mapper.ProductSkuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 库存异步入库消费者
 * - TOPIC_STOCK_DEDUCT：扣减DB库存（下单锁定）
 * 消息格式: {"skuId":1,"count":1,"type":"lock"|"unlock"}
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_STOCK_DEDUCT,
        consumerGroup = "maket-product-stock-deduct")
public class StockDeductConsumer implements RocketMQListener<String> {

    private final ProductSkuMapper skuMapper;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        try {
            JsonNode json = objectMapper.readTree(message);
            Long skuId = json.get("skuId").asLong();
            int count = json.get("count").asInt();
            String type = json.get("type").asText();

            int rows;
            if ("lock".equals(type)) {
                rows = skuMapper.lockStock(skuId, count);
                log.info("DB库存锁定成功, skuId={}, count={}, rows={}", skuId, count, rows);
            } else {
                rows = skuMapper.unlockStock(skuId, count);
                log.info("DB库存释放成功, skuId={}, count={}, rows={}", skuId, count, rows);
            }
            if (rows <= 0) {
                log.warn("DB库存操作失败, 可能库存不足, skuId={}, count={}, type={}", skuId, count, type);
                throw new RuntimeException("DB库存操作失败");
            }
        } catch (Exception e) {
            log.error("处理库存消息失败: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}
