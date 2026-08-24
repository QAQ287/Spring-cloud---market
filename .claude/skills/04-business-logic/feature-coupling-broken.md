# 功能联动失效

## 现象
新增功能（如满减）后，未考虑与已有功能（如优惠券）的互斥/叠加规则。用户既用了优惠券又享了满减，违背业务约束。

## 检测
新增任一折扣/营销功能时，列出所有已有折扣类型的交叉表，逐格确认规则：

|  | 优惠券 | 红包 | 满减 |
|---|---|---|---|
| 优惠券 | — | 可叠加 | 看配置 |
| 红包 | 可叠加 | — | 看配置 |
| 满减 | 看配置 | 看配置 | — |

## 修复
在联动点（通常是 `watch` 或选中变更回调）中加入互斥校验：

```typescript
// Checkout.vue —— 选中优惠券/红包时检查满减是否可叠加
const calculateFullReductionAmount = async () => {
  if (goodsTotal.value <= 0) { fullReductionAmount.value = 0; return }

  // 不可叠加规则：满减 stackable===0 时，若已选优惠券或红包则满减归零
  const hasNonStackable = activeFullReductions.value.some((fr: any) => fr.stackable === 0)
  if ((selectedCouponId.value || selectedRedPacketId.value) && hasNonStackable) {
    fullReductionAmount.value = 0
    return
  }

  const res = await calculateFullReduction(goodsTotal.value)
  fullReductionAmount.value = Number(res.data) || 0
}
```

同时在该功能的 `watch` 或 `@change` 中重新触发联动校验：
```typescript
watch(goodsTotal, () => {
  calculateFullReductionAmount()
  if (selectedCouponId.value) handleCouponChange(selectedCouponId.value)
  if (selectedRedPacketId.value) handleRedPacketChange(selectedRedPacketId.value)
})
```
