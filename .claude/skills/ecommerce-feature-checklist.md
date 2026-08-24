# 电商C端功能检查与开发框架

## 适用场景
对 Spring Cloud + Vue3 电商项目进行 C 端功能完整度检查、缺失补全、用户视角验证。

## 功能检查四维度

### 1. 基础导购
| 检查项 | 关键文件/API | 验证标准 |
|---|---|---|
| 首页推荐 | `Home.vue` + `/product/recommend` | 推荐商品加载，Banner不依赖占位数据 |
| 分类导航 | 分类树组件 + `/product/category/tree` | 点击跳转列表页带categoryId |
| 搜索/联想 | AppHeader + `/search/suggest` + `/search/hot` | suggestions下拉，热搜词可点击 |
| 商品详情 | `ProductDetail.vue` + `/product/detail/{id}` | SKU切换价格联动，评价列表，问答区 |
| 评价问答 | `/product/evaluation/{id}` + `/question/list` | 评分+图片，提问/回答 |
| 收藏/加购 | `/user/favorite/toggle` + `/cart/add` | 未登录提示→跳转登录 |

### 2. 交易流程
| 检查项 | 关键文件/API | 验证标准 |
|---|---|---|
| 购物车 | `Cart.vue` + `/cart/**` | 增删改查、全选/单选、去结算 |
| 结算页 | `Checkout.vue` + `/order/create` | 地址、配送、支付、优惠券/红包/满减、幂等提交 |
| 地址管理 | `AddressManage.vue` + `/user/address/**` | 最多5个，默认地址 |
| 优惠券 | `CouponCenter.vue` + `/marketing/coupon/**` | 领取/使用/状态筛选 |
| 红包 | `RedPacketCenter.vue` + `/marketing/redpacket/**` | 领取/使用/过期显示 |
| 满减 | 结算页集成 + `/marketing/full-reduction/**` | 自动匹配最优，不可叠加规则 |

### 3. 支付履约
| 检查项 | 关键文件/API | 验证标准 |
|---|---|---|
| 多渠道支付 | `Payment.vue` + `/pay/create` | 微信/支付宝/余额 |
| 支付回调 | `/pay/notify/wechat` + `/pay/notify/alipay` | 幂等处理，MQ消息发送 |
| 订单状态 | `/order/list` + `/order/detail/{sn}` | 5种状态Tab，操作按钮按状态可见 |
| 物流跟踪 | `Logistics.vue` + `/logistics/**` | 时间线轨迹 |
| 售后 | `AfterSale.vue` + `/order/after-sale/apply` | 退款/退货退款/换货 |

### 4. 会员体系
| 检查项 | 关键文件/API | 验证标准 |
|---|---|---|
| 注册登录 | `Login.vue` + `/auth/login` + `/auth/register` | 验证码注册，登录后回跳原页面 |
| 密码重置 | `Login.vue`弹窗 + `/auth/password/reset` | 验证码确认 |
| 积分 | `Points.vue` + `/points/**` | 签到、积分记录、等级进度 |
| 等级权益 | `/member/benefits/level/{level}` | 等级折扣、专享权益 |
| 消息推送 | `Messages.vue` + `/message/**` + MQ消费 | 已读/删除，支付通知 |
| 头像上传 | `Profile.vue` + `/file/upload/avatar` | JPG/PNG≤2MB，store同步 |

## 新增功能开发顺序

### 后端四层
```
Entity → Mapper → Service → Controller
```

### 前端三层
```
API模块 → 页面组件 → 路由注册
```

### 集成检查点
- [ ] 网关路由: `application.yml` 中 Path 谓词完备
- [ ] 网关白名单: `AuthGlobalFilter` 放行公开接口
- [ ] SQL DDL: `init.sql` 表结构完整
- [ ] DTO同步: 前端参数 ↔ DTO字段 ↔ Entity字段一致
- [ ] 金额一致性: `payAmount = totalAmount + freight - 总优惠`，前后端公式相同
- [ ] 文件上传: 网关有 `/api/file/**` 路由

## 3轮用户验证法

| 轮次 | 焦点 | 方法 |
|---|---|---|
| 第1轮 | 完整性 | 逐一走通用户旅程，列出缺失/错误项 |
| 第2轮 | API一致性 | 逐条比对前后端路径、参数名、HTTP方法 |
| 第3轮 | 约束规则 | 检查优惠条件、上限、叠加规则、幂等防重 |
