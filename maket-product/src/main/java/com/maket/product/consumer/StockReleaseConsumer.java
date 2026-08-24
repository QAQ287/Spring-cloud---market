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
 * 库存释放消费者 - 监听 TOPIC_STOCK_RELEASE
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_STOCK_RELEASE,
        consumerGroup = "maket-product-stock-release")
public class StockReleaseConsumer implements RocketMQListener<String> {

    private final ProductSkuMapper skuMapper;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        try {
            JsonNode json = objectMapper.readTree(message);
            Long skuId = json.get("skuId").asLong();
            int count = json.get("count").asInt();
            int rows = skuMapper.unlockStock(skuId, count);
            log.info("DB库存释放成功, skuId={}, count={}, rows={}", skuId, count, rows);
            if (rows <= 0) {
                log.warn("DB库存释放失败, skuId={}, count={}", skuId, count);
            }
        } catch (Exception e) {
            log.error("处理库存释放消息失败: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}
