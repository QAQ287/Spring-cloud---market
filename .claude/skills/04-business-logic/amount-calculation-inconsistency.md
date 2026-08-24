# 金额前后端计算不一致

## 现象
前端结算页显示的"应付金额"与后端创建订单后返回的 `payAmount` 数值不同，用户看到的与实际扣款不一致。

## 检测
对比两处公式：

- 前端 `Checkout.vue`：`payAmount = Math.max(0, goodsTotal + freight - totalDiscount)`
- 后端 `OrderService.createOrder()`：`payAmount = totalAmount + freight - totalReduction`

两者必须逐项对齐。`totalDiscount`/`totalReduction` 的组成也必须一致。

## 修复
统一公式，新增折扣类型时必须两端同步更新：

```typescript
// 前端 Checkout.vue —— 必须包含所有折扣类型
const payAmount = computed(() => {
  const totalDiscount = couponAmount.value + redPacketAmount.value + fullReductionAmount.value
  return Math.max(0, goodsTotal.value + freightAmount.value - totalDiscount)
})
```

```java
// 后端 OrderService.java —— 必须与前端一致
BigDecimal totalReduction = order.getCouponAmount()
    .add(order.getRedPacketAmount())
    .add(order.getFullReductionAmount());
order.setPayAmount(totalAmount.add(order.getFreightAmount()).subtract(totalReduction));
```

> **规则**：打折顺序不影响——总优惠 = 优惠券 + 红包 + 满减，三项叠加后从商品总额+运费中扣除。
