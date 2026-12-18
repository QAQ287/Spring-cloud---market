package com.maket.order.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maket.common.constant.MqConst;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_PAY_SUCCESS, consumerGroup = "maket-order-pay-success")
public class OrderPaySuccessConsumer implements RocketMQListener<String> {

    private final OrderService orderService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        try {
            JsonNode json = objectMapper.readTree(message);
            String orderSn = json.get("orderSn").asText();
            String paySn = json.get("paySn").asText();
            int payType = json.get("payType").asInt();
            orderService.paySuccess(orderSn, paySn, payType);
        } catch (BizException e) {
            if (e.getCode() == ErrorCode.ORDER_STATUS_ERROR.getCode()) {
                log.warn("支付补偿跳过, message={}, msg={}", message, e.getMessage());
                return;
            }
            throw new RuntimeException(e);
        } catch (Exception e) {
            log.error("支付成功补偿失败: {}", message, e);
            throw new RuntimeException(e);
        }
    }
}
