# 新字段未贯穿全链路

## 现象
前端页面新增了字段并通过API传给后端，但后端收不到或数据库中不存在该列，导致数据丢失或报错。

## 检测
新增功能时，逐一核对以下5层是否都有该字段：

```
[] 前端请求参数（API调用传了什么）
[] 后端 DTO（CreateXxxDTO.java 有没有这个字段）
[] 后端 Entity（Xxx.java @TableField 有没有）
[] 后端 Service（createXxx() 有没有 set该字段）
[] 数据库 DDL（init.sql 表有没有这一列）
```

## 修复
缺哪层补哪层，字段名保持一致（Java驼峰 ↔ SQL下划线，MyBatis-Plus自动转换）。

```java
// ❌ 前端传了 redPacketAmount，但DTO没收
public class CreateOrderDTO {
    private BigDecimal couponAmount;
    // 缺少 redPacketAmount
}

// ✅ 补齐
public class CreateOrderDTO {
    private BigDecimal couponAmount;
    private Long redPacketId;
    private BigDecimal redPacketAmount;   // 新增
    private BigDecimal fullReductionAmount; // 新增
}
```
