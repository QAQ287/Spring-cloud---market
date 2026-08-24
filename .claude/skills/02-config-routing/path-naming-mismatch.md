# 路径命名不一致

## 现象
前端请求 `/marketing/redpacket/available`，后端Controller映射 `/marketing/redPacket/available`，大小写或命名风格不一致，返回404。

## 检测
逐字符比对两处路径：
1. 后端：`@RequestMapping` + `@GetMapping/@PostMapping` 拼接
2. 前端：`api/xxx.ts` 中 `url` 字段

## 修复
统一使用短横线风格（kebab-case），Java中 `@RequestMapping` 写死路径不受驼峰影响。

```
正确: /marketing/full-reduction/active
错误: /marketing/fullReduction/active

正确: /marketing/redpacket/available
错误: /marketing/redPacket/available

正确: /order/after-sale/apply
错误: /order/afterSale/apply

正确: /marketing/group-buy/active
错误: /marketing/groupBuy/active
```
