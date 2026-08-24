# Maket 高并发电商系统

基于 Vue3 + Spring Cloud Alibaba 的高并发电商系统，包含用户端、商家后台、运营后台三大前端应用。

## 技术栈

### 后端
- Java 17
- Spring Boot 3.2.4
- Spring Cloud 2023.0.0
- Spring Cloud Alibaba 2023.0.1.0
- MySQL 8.0 + Redis + Elasticsearch
- RocketMQ + Nacos + Sentinel

### 前端
- Vue 3.4 + TypeScript
- Vite 5 + Element Plus
- Pinia + Vue Router
- Axios + ECharts

## 项目结构

```
SpringcloudMaket/
├── maket-common          # 公共模块
├── maket-gateway         # API网关 (8080)
├── maket-auth            # 认证服务 (8081)
├── maket-user            # 用户服务 (8082)
├── maket-product         # 商品服务 (8083)
├── maket-search          # 搜索服务 (8084)
├── maket-cart            # 购物车服务 (8085)
├── maket-order           # 订单服务 (8086)
├── maket-pay             # 支付服务 (8087)
├── maket-marketing       # 营销服务 (8088)
├── maket-store           # 商家服务 (8089)
├── maket-admin           # 运营后台 (8090)
├── maket-message         # 消息服务 (8091)
├── frontend              # Vue3前端
│   ├── src
│   │   ├── api          # API接口
│   │   ├── router       # 路由配置
│   │   ├── stores       # Pinia状态管理
│   │   ├── utils        # 工具类
│   │   └── views        # 页面组件
│   └── package.json
└── sql                   # 数据库脚本
```

## 快速开始

### 环境要求
- JDK 17+
- Node.js 18+
- MySQL 8.0+
- Redis 6.0+
- Elasticsearch 8.x
- RocketMQ 5.x
- Nacos 2.x

### 后端启动

1. 初始化数据库
```bash
mysql -u root -p < sql/init.sql
```

2. 启动Nacos、Redis、Elasticsearch、RocketMQ

3. 编译打包
```bash
mvn clean package -DskipTests
```

4. 启动各微服务（按顺序）
```bash
java -jar maket-gateway/target/maket-gateway-1.0.0.jar
java -jar maket-auth/target/maket-auth-1.0.0.jar
java -jar maket-user/target/maket-user-1.0.0.jar
# ... 其他服务
```

### 前端启动

```bash
cd frontend
npm install

# 用户端
npm run dev:customer

# 商家端
npm run dev:merchant

# 运营后台
npm run dev:admin
```

## 核心功能

### 用户端
- 首页推荐、分类导航、搜索联想
- 商品详情、评价问答、收藏加购
- 购物车、下单结算、多渠道支付
- 订单管理、物流跟踪、售后申请
- 会员体系、积分等级、消息推送

### 商家端
- 商品上架下架、SKU管理、库存管理
- 订单处理、发货、对账、售后
- 限时活动、拼团、秒杀、分销
- 数据看板：销量、访客、转化、营收

### 运营后台
- RBAC权限管理、角色菜单配置
- 活动运营、会场搭建、排期管理
- 配置中心、系统参数、字典管理
- 数据分析：大盘数据、用户画像、流量分析

## 高并发优化

1. **缓存策略**
   - Redis缓存热点数据（商品、分类）
   - 本地缓存 + 分布式缓存二级缓存
   - 缓存预热、缓存穿透保护

2. **数据库优化**
   - MyBatis Plus分页查询
   - 索引优化、读写分离
   - 乐观锁防止超卖

3. **异步处理**
   - RocketMQ异步解耦（订单创建、支付回调）
   - 延迟队列实现订单超时取消
   - 削峰填谷应对秒杀场景

4. **限流降级**
   - Sentinel网关限流
   - 接口级别限流（短信验证码）
   - 熔断降级保护

5. **分布式锁**
   - Redisson分布式锁
   - 库存扣减原子操作
   - 防重复提交

## API文档

启动各服务后访问：
- 认证服务：http://localhost:8081/doc.html
- 用户服务：http://localhost:8082/doc.html
- 商品服务：http://localhost:8083/doc.html
- ...

## License

MIT
