# MQ消息格式不匹配

## 现象
生产者发送的是纯字符串（如 `orderSn`），消费者按JSON解析（如 `json.get("userId")`），消息消费时报 `JsonParseException` 或静默失败。

## 检测
对比生产者 `convertAndSend(topic, payload)` 的payload类型与消费者 `onMessage(String msg)` 中的解析逻辑是否一致。

## 修复
双方统一使用JSON字符串格式，字段名保持一致。

```java
// ❌ 生产者——只发送orderSn字符串
rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_PAY, payOrder.getOrderSn());

// ✅ 生产者——发送JSON含userId
String jsonMsg = String.format(
    "{\"userId\":%d,\"orderSn\":\"%s\",\"payAmount\":%s}",
    payOrder.getUserId(), payOrder.getOrderSn(), payOrder.getAmount());
rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_PAY, jsonMsg);
```

```java
// ✅ 消费者——对应解析JSON
public void onMessage(String message) {
    JsonNode json = objectMapper.readTree(message);
    Long userId = json.get("userId").asLong();
    String orderSn = json.get("orderSn").asText();
    // ...
}
```
