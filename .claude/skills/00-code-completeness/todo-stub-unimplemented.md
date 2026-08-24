# TODO/存根未实现

## 现象
代码中存在 `// TODO:` 注释或存根实现（`setTimeout`模拟、`log.info`占位），功能表象正常但实际不生效。

## 检测
```bash
grep -rn "TODO\|FIXME\|待完成\|待办\|stub\|mock" src/ --include="*.java" --include="*.ts" --include="*.vue"
```

## 修复
每处TODO必须实现真实调用或彻底删除。不允许提交任何含TODO的代码。

```java
// ❌ 修复前
// TODO: 发送秒杀消息到MQ，异步创建订单
log.info("秒杀成功, userId={}, activityId={}", userId, activityId);

// ✅ 修复后
String msg = String.format("{\"userId\":%d,\"activityId\":%d}", userId, activityId);
rocketMQTemplate.convertAndSend(MqConst.TOPIC_SECKILL, msg);
```
