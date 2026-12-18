package com.maket.order.consumer;

import com.maket.common.constant.MqConst;
import com.maket.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_ORDER_TIMEOUT, consumerGroup = "maket-order-timeout")
public class OrderTimeoutConsumer implements RocketMQListener<String> {

    private final OrderService orderService;

    @Override
    public void onMessage(String orderSn) {
        log.info("收到订单超时消息, orderSn={}", orderSn);
        if (orderSn != null && orderSn.startsWith("FINAL:")) {
            orderService.systemCancelFinal(orderSn.substring("FINAL:".length()));
            return;
        }
        orderService.systemCancelIfUnpaid(orderSn);
    }
}
